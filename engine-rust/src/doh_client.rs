use anyhow::{anyhow, Result};
use reqwest::Client;
use std::time::Duration;

#[derive(Clone)]
pub struct DohClient {
    url: String,
    http: Client,
}

impl DohClient {
    pub fn new(url: String, socks5_addr: Option<&str>) -> Result<Self> {
        let mut builder = Client::builder().timeout(Duration::from_secs(8));
        if let Some(socks) = socks5_addr {
            if !socks.trim().is_empty() {
                let proxy = reqwest::Proxy::all(format!("socks5h://{}", socks))?;
                builder = builder.proxy(proxy);
            }
        }
        Ok(Self {
            url,
            http: builder.build()?,
        })
    }

    pub async fn query(&self, dns_wire_packet: &[u8]) -> Result<Vec<u8>> {
        let resp = self
            .http
            .post(&self.url)
            .header("Content-Type", "application/dns-message")
            .header("Accept", "application/dns-message")
            .body(dns_wire_packet.to_vec())
            .send()
            .await?;

        if !resp.status().is_success() {
            return Err(anyhow!("DoH HTTP status {}", resp.status()));
        }
        Ok(resp.bytes().await?.to_vec())
    }
}
