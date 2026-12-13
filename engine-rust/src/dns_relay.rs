use crate::doh_client::DohClient;
use anyhow::Result;
use std::sync::Arc;
use tokio::net::UdpSocket;

pub async fn run_dns_relay(listen_addr: String, doh: Arc<DohClient>) -> Result<()> {
    let socket = Arc::new(UdpSocket::bind(&listen_addr).await?);
    println!("dnsgw relay: {}", listen_addr);
    println!("LocalDnsForwarder (DoH) started");

    let mut buf = vec![0u8; 4096];
    loop {
        let (len, peer) = socket.recv_from(&mut buf).await?;
        let req_packet = buf[..len].to_vec();
        let doh_clone = Arc::clone(&doh);
        let sock_clone = Arc::clone(&socket);

        tokio::spawn(async move {
            match doh_clone.query(&req_packet).await {
                Ok(ans) => {
                    let _ = sock_clone.send_to(&ans, peer).await;
                }
                Err(e) => {
                    eprintln!("DoH query error: {}", e);
                }
            }
        });
    }
}
