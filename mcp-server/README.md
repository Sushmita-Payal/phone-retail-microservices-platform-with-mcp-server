# Local Phone Retail MCP server
Copy this folder into the repository root. It has a standalone Maven parent to isolate Spring AI dependencies. Optionally add `<module>mcp-server</module>` to the root modules. Import its pom in IntelliJ and run `clean package -DskipTests` for this module. Java 21 required. Spring AI 2.1.0 / Boot 4.1.1 chosen; compilation not verified here.

Start existing Docker Compose stack. In PowerShell set RETAIL_USERNAME and RETAIL_PASSWORD to local test credentials (prefer customer; admin only if specifically testing admin-only inventory). The demo uses existing Keycloak password grant, not production OAuth. Never commit credentials. One process represents one configured identity; gateway determines actual authorization. No automatic privilege escalation. For production use per-user delegated OAuth and authenticated transport.

```powershell
$env:RETAIL_USERNAME = Read-Host 'Keycloak test username'
$env:RETAIL_PASSWORD = Read-Host 'Keycloak test password' -MaskInput
npx -y @modelcontextprotocol/inspector java -jar target/mcp-server-1.0.0-SNAPSHOT.jar
```
Run from mcp-server directory. Requires Node.js and npx. Inspector launches the STDIO process; check inherited environment or supply variables in Inspector's local environment settings. List tools and test listProducts, then checkInventory (role permitting), getOrderStatus and getPaymentStatus. To demo writing, set `$env:RETAIL_ALLOW_ORDERS = 'true'` before launching Inspector; enable client approval for each write. The server flag is a local opt-in, not proof of human confirmation. Never use with untrusted clients. No retries of POST. If createOrder returns PENDING, query status separately. Ensure WireMock restored to approved=true before successful demo. No modifications to existing services.

Desktop MCP clients supporting STDIO can launch `java` with arguments `-jar`, absolute path to JAR. Supply credentials using the client's secure environment configuration. Do not expose the local server publicly. ChatGPT web cannot directly launch this local process.
