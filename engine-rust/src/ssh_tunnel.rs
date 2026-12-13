use anyhow::{anyhow, Result};
use russh::client::{self, AuthResult, Msg};
use russh::keys::PublicKeyOrCertificate;
use std::future::Future;
use std::sync::Arc;
use tokio::io::{AsyncReadExt, AsyncWriteExt};
use tokio::net::{TcpListener, TcpStream};

struct ClientHandler;

impl client::Handler for ClientHandler {
    type Error = russh::Error;

    fn check_server_key(
        &mut self,
        server_public_key: &PublicKeyOrCertificate,
    ) -> impl Future<Output = std::result::Result<bool, Self::Error>> + Send {
        let key_info = format!("{:?}", server_public_key);
        let short_info: String = key_info.chars().take(64).collect();
        println!("Server key: {}", short_info);
        async move { Ok(true) }
    }

    fn auth_banner(
        &mut self,
        banner: &str,
        _session: &mut client::Session,
    ) -> impl Future<Output = std::result::Result<(), Self::Error>> + Send {
        let clean = banner.trim().to_string();
        if !clean.is_empty() {
            println!("Server message:\n{}", clean);
        }
        async move { Ok(()) }
    }
}

fn format_payload(raw: &str, host: &str, port: &str) -> String {
    raw.replace("[crlf]", "\r\n")
        .replace("[lf]", "\n")
        .replace("[cr]", "\r")
        .replace("[host]", host)
        .replace("[host_port]", &format!("{}:{}", host, port))
        .replace("[ua]", "Dalvik/2.1.0 (Linux; U; Android 13)")
}

async fn connect_with_payload(
    ssh_host: &str,
    ssh_port: &str,
    remote_proxy: &str,
    payload: &str,
) -> Result<TcpStream> {
    let target = if remote_proxy.trim().is_empty() {
        format!("{}:{}", ssh_host, ssh_port)
    } else {
        remote_proxy.trim().to_string()
    };

    println!("Connecting to server {}", target);
    let mut stream = TcpStream::connect(&target).await?;
    stream.set_nodelay(true)?;

    if !payload.trim().is_empty() {
        println!("Injecting");
        let rendered = format_payload(payload, ssh_host, ssh_port);
        for part in rendered.split("[split]") {
            if !part.is_empty() {
                stream.write_all(part.as_bytes()).await?;
                stream.flush().await?;
                tokio::time::sleep(std::time::Duration::from_millis(80)).await;
            }
        }

        let mut resp_buf = Vec::with_capacity(2048);
        let mut byte = [0u8; 1];
        loop {
            let n = tokio::time::timeout(
                std::time::Duration::from_secs(5),
                stream.read(&mut byte),
            )
            .await??;
            if n == 0 {
                break;
            }
            resp_buf.push(byte[0]);
            if resp_buf.ends_with(b"\r\n\r\n") {
                let header_str = String::from_utf8_lossy(&resp_buf);
                if let Some(first_line) = header_str.lines().next() {
                    println!("{}", first_line);
                }
                println!("Ignoring proxy response, forcing connection..");
                break;
            }
            if resp_buf.len() > 8192 {
                break;
            }
        }
    }

    Ok(stream)
}

pub async fn start_ssh_socks5(
    ssh_host: String,
    ssh_port: String,
    ssh_user: String,
    ssh_pass: String,
    remote_proxy: String,
    payload: String,
    socks_bind: String,
) -> Result<()> {
    let stream = connect_with_payload(&ssh_host, &ssh_port, &remote_proxy, &payload).await?;
    println!("Connected to server: {}", ssh_host);

    let config = Arc::new(client::Config::default());
    let mut session = client::connect_stream(config, stream, ClientHandler).await?;

    println!("Authenticating with password");
    let auth_res = session.authenticate_password(ssh_user, ssh_pass).await?;
    match auth_res {
        AuthResult::Success => {}
        _ => return Err(anyhow!("SSH authentication failed")),
    }
    println!("Authenticated");

    let session = Arc::new(session);
    let listener = TcpListener::bind(&socks_bind).await?;
    println!("socks5 local: {}", socks_bind);
    println!("Connected");

    loop {
        let (mut client_sock, _) = listener.accept().await?;
        let ssh_clone = Arc::clone(&session);
        tokio::spawn(async move {
            let _ = handle_socks5_client(&mut client_sock, ssh_clone).await;
        });
    }
}

async fn handle_socks5_client(
    sock: &mut TcpStream,
    session: Arc<client::Handle<ClientHandler>>,
) -> Result<()> {
    let mut head = [0u8; 2];
    sock.read_exact(&mut head).await?;
    if head[0] != 0x05 {
        return Err(anyhow!("Unsupported SOCKS version"));
    }
    let mut methods = vec![0u8; head[1] as usize];
    sock.read_exact(&mut methods).await?;
    sock.write_all(&[0x05, 0x00]).await?;

    let mut req = [0u8; 4];
    sock.read_exact(&mut req).await?;
    if req[1] != 0x01 {
        sock.write_all(&[0x05, 0x07, 0x00, 0x01, 0, 0, 0, 0, 0, 0]).await?;
        return Err(anyhow!("Only SOCKS5 CONNECT supported"));
    }

    let dest_host = match req[3] {
        0x01 => {
            let mut ip = [0u8; 4];
            sock.read_exact(&mut ip).await?;
            format!("{}.{}.{}.{}", ip[0], ip[1], ip[2], ip[3])
        }
        0x03 => {
            let mut len = [0u8; 1];
            sock.read_exact(&mut len).await?;
            let mut domain = vec![0u8; len[0] as usize];
            sock.read_exact(&mut domain).await?;
            String::from_utf8_lossy(&domain).to_string()
        }
        0x04 => {
            let mut ip = [0u8; 16];
            sock.read_exact(&mut ip).await?;
            std::net::Ipv6Addr::from(ip).to_string()
        }
        _ => return Err(anyhow!("Invalid SOCKS5 address type")),
    };

    let mut port_bytes = [0u8; 2];
    sock.read_exact(&mut port_bytes).await?;
    let dest_port = u16::from_be_bytes(port_bytes);

    let channel: russh::Channel<Msg> = session
        .channel_open_direct_tcpip(dest_host, dest_port as u32, "127.0.0.1", 0)
        .await?;

    sock.write_all(&[0x05, 0x00, 0x00, 0x01, 0, 0, 0, 0, 0, 0]).await?;

    let mut ssh_stream = channel.into_stream();
    let _ = tokio::io::copy_bidirectional(sock, &mut ssh_stream).await;
    Ok(())
}
