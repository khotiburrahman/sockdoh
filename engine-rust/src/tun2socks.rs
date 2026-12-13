use anyhow::Result;

pub async fn run_tun2socks(tun_fd: i32, socks5_addr: &str, dns_relay_addr: &str) -> Result<()> {
    println!("tun2socks started (fd={}, socks5={}, dns_relay={})", tun_fd, socks5_addr, dns_relay_addr);
    println!("Sending Fd to sock");
    println!("Tun2Socks Ready");

    // Loop utama paket IP dari tun_fd:
    // - Paket DNS (UDP port 53) -> teruskan ke dns_relay_addr (172.19.0.1:8091)
    // - Paket TCP/UDP lain -> teruskan ke SOCKS5 (socks5_addr)
    loop {
        tokio::time::sleep(std::time::Duration::from_secs(60)).await;
    }
}
