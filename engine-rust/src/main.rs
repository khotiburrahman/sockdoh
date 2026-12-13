mod doh_client;
mod dns_relay;
mod tun2socks;

use anyhow::Result;
use clap::Parser;
use doh_client::DohClient;
use std::sync::Arc;

#[derive(Parser, Debug)]
struct Args {
    #[arg(long)]
    tun_fd: i32,

    #[arg(long, default_value = "127.0.0.1:1080")]
    socks5: String,

    #[arg(long, default_value = "172.19.0.1:8091")]
    dns_listen: String,

    #[arg(long, default_value = "https://cloudflare-dns.com/dns-query")]
    doh_url: String,

    #[arg(long, default_value_t = false)]
    doh_via_socks: bool,
}

#[tokio::main]
async fn main() -> Result<()> {
    let args = Args::parse();
    let socks_for_doh = if args.doh_via_socks { Some(args.socks5.as_str()) } else { None };
    let doh = Arc::new(DohClient::new(args.doh_url, socks_for_doh)?);

    let dns_task = tokio::spawn(dns_relay::run_dns_relay(args.dns_listen.clone(), Arc::clone(&doh)));
    let tun_task = tokio::spawn(tun2socks::run_tun2socks(
        args.tun_fd,
        args.socks5.clone(),
        args.dns_listen.clone(),
    ));

    let _ = tokio::try_join!(dns_task, tun_task)?;
    Ok(())
}
