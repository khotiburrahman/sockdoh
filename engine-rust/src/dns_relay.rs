use crate::doh_client::DohClient;
use anyhow::Result;
use std::sync::Arc;
use tokio::net::UdpSocket;

pub async fn run_dns_relay(listen_addr: &str, doh: Arc<DohClient>) -> Result<()> {
    let socket = UdpSocket::bind(listen_addr).await?;
    println!("LocalDnsForwarder (DoH) started on {}", listen_addr);

    let mut buf = vec![0u8; 4096];
    loop {
        let (len, peer) = socket.recv_from(&mut buf).await?;
        let req_packet = buf[..len].to_vec();
        let doh_clone = Arc::clone(&doh);
        let sock_clone = socket.local_addr()?;
        let _ = sock_clone;

        tokio::spawn(async move {
            match doh_clone.query(&req_packet).await {
                Ok(ans) => {
                    if let Ok(reply_sock) = UdpSocket::bind("0.0.0.0:0").await {
                        let _ = reply_sock.send_to(&ans, peer).await;
                    }
                }
                Err(e) => {
                    eprintln!("DoH query error: {}", e);
                }
            }
        });
    }
}
