mod dns_relay;
mod doh_client;
mod ssh_tunnel;
mod tun2socks;

use anyhow::Result;
use clap::Parser;
use doh_client::DohClient;
use std::sync::Arc;

#[derive(Parser, Debug)]
struct Args {
    #[arg(long)]
    tun_fd: i32,

    #[arg(long, default_value_t = 1500)]
    mtu: u16,

    #[arg(long)]
    ssh_host: String,

    #[arg(long, default_value = "443")]
    ssh_port: String,

    #[arg(long)]
    ssh_user: String,

    #[arg(long)]
    ssh_pass: String,

    #[arg(long, default_value = "")]
    remote_proxy: String,

    #[arg(long, default_value = "")]
    payload: String,

    #[arg(long, default_value = "127.0.0.1:1080")]
    socks5: String,

    #[arg(long, default_value = "172.19.0.1:8091")]
    dns_listen: String,

    #[arg(long, default_value = "https://cloudflare-dns.com/dns-query")]
    doh_url: String,
}

#[tokio::main]
async fn main() -> Result<()> {
    let args = Args::parse();

    // 1. Jalankan SSH + Payload Injector -> SOCKS5 lokal (127.0.0.1:1080)
    let ssh_task = tokio::spawn(ssh_tunnel::start_ssh_socks5(
        args.ssh_host,
        args.ssh_port,
        args.ssh_user,
        args.ssh_pass,
        args.remote_proxy,
        args.payload,
        args.socks5.clone(),
    ));

    // Beri jeda singkat agar SOCKS5 lokal siap sebelum DoH & tun2socks menerima trafik
    tokio::time::sleep(std::time::Duration::from_millis(800)).await;

    // 2. Jalankan DoH DNS Relay lewat SOCKS5 tunnel
    let doh = Arc::new(DohClient::new(args.doh_url, Some(&args.socks5))?);
    let dns_task = tokio::spawn(dns_relay::run_dns_relay(
        args.dns_listen.clone(),
        Arc::clone(&doh),
    ));

    // 3. Jalankan tun2socks pada tun_fd
    let dns_ip = args.dns_listen.split(':').next().unwrap_or("172.19.0.1");
    let tun_task = tokio::spawn(tun2socks::run_tun2socks(
        args.tun_fd,
        args.mtu,
        &args.socks5,
        dns_ip,
    ));

    tokio::select! {
        r = ssh_task => { r??; }
        r = dns_task => { r??; }
        r = tun_task => { r??; }
    }
    Ok(())
}
