use anyhow::Result;
use std::net::{IpAddr, Ipv4Addr};
use std::str::FromStr;
use tun2proxy::{ArgDns, Args, CancellationToken, ProxyParameters};

pub async fn run_tun2socks(
    tun_fd: i32,
    mtu: u16,
    socks5_addr: String,
    dns_relay_ip: String,
) -> Result<()> {
    let proxy = ProxyParameters::from_str(&format!("socks5://{}", socks5_addr))?;
    let dns_ip: IpAddr = dns_relay_ip
        .parse()
        .unwrap_or(IpAddr::V4(Ipv4Addr::new(172, 19, 0, 1)));

    let mut args = Args::default();
    args.proxy = proxy;
    args.tun_fd = Some(tun_fd);
    args.close_fd_on_drop = Some(true);
    args.mtu = mtu;
    args.dns = ArgDns::OverTcp;
    args.dns_addr = dns_ip;
    args.exit_on_fatal_error = true;

    println!("tun2socks started");
    println!("Sending Fd to sock");
    println!("Tun2Socks Ready");

    let cancel = CancellationToken::new();
    tun2proxy::general_run_async(args, 5, false, cancel).await?;
    Ok(())
}
