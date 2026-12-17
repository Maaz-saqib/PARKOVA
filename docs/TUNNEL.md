# Share PARKOVA through Cloudflare Tunnel

Run from the project root:

```powershell
.\start-tunnel.ps1
```

The launcher starts the built unified Spring Boot/React application on loopback port 8081 with the postgres and showcase profiles, reads database settings from the ignored `.env` file, keeps videos in `backend/media`, waits for database/media readiness, then starts a temporary public HTTPS tunnel. Open the printed `https://...trycloudflare.com` URL. The visible Demo Switcher signs in with Driver123!, Guard123!, and Admin123! for the corresponding @smartparking.local accounts.

Showcase mode restores those three demo passwords on startup while preserving existing account IDs and bookings. Anyone with the public link can use the displayed Admin account. This is an intentional college demonstration configuration. The separate production profile still rejects shared demo passwords, and the showcase initializer never runs when production is active.

Keep the terminal, computer and internet connection running. Ctrl+C stops sharing and the backend started by this launcher. The URL changes when the tunnel is recreated. Use the public HTTPS address for login: this mode uses secure session cookies. Stop an existing backend on port 8081 before launching.

The tunnel publishes the frontend, API, videos and WebSocket endpoint under one origin. Spring processes forwarded headers and WebSockets accept the same origin only. Database credentials stay on the backend. Supabase stores database records; uploaded videos remain on this computer and should be backed up separately.

If cloudflared is missing, download the official Windows executable from https://developers.cloudflare.com/cloudflare-one/networks/connectors/cloudflare-tunnel/downloads/ and place it in `tmp/cloudflared.exe`, or install it on PATH. Build the application before launching if source code changed.

Quick Tunnels are for demonstrations and have no uptime guarantee. A stable address requires a configured Cloudflare Tunnel and hostname. This launcher does not create a Windows startup service or keep the computer awake. Large video uploads can hit Cloudflare request limits; upload large clips locally before starting the public demo.
