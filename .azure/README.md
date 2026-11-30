# Deploy OWL Marketplace to Azure App Service

These steps target an existing **Linux App Service using the Java SE 17 stack** and an **Azure Database for MySQL Flexible Server**. Forrest Moulin added the Azure hosting integration to the team project. The local H2 profile is for development. Select the Java SE stack in the app's configuration to run the executable Spring Boot JAR. [Azure Java configuration](https://learn.microsoft.com/en-us/azure/app-service/configure-language-java)

1. Build the application with Java 17. Run `./gradlew clean build` on macOS or Linux, or `.\gradlew.bat clean build` on Windows. Use the executable JAR from `build/libs/`.
2. Create the database and an app-specific MySQL user with access to OWL's schema. Configure networking so the app can reach the database. With OWL's default Hibernate `update` setting, the user also needs permission for schema updates. [MySQL Flexible Server connectivity](https://learn.microsoft.com/en-us/azure/mysql/flexible-server/how-to-connect-tls-ssl)
3. Enable the app's **system-assigned managed identity**. Open your Key Vault, create secrets for the database password and the optional Google Geocoding key, and give the identity the **Key Vault Secrets User** role if the vault uses Azure RBAC. For a vault using access policies, grant the identity permission to get secrets. Ensure a network-restricted vault is reachable from the app. [App Service Key Vault references](https://learn.microsoft.com/en-us/azure/app-service/app-service-key-vault-references)
4. Set the following values in App Service under **Settings → Environment variables → App settings**. Replace the example host, database, user, and vault names with your own. Enter the actual secret values in Key Vault.

| App setting | Example value |
| --- | --- |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://SERVER.mysql.database.azure.com:3306/owl?sslMode=VERIFY_IDENTITY` |
| `SPRING_DATASOURCE_USERNAME` | `owl_app` |
| `SPRING_DATASOURCE_PASSWORD` | `@Microsoft.KeyVault(SecretUri=https://VAULT.vault.azure.net/secrets/owl-db-password/)` |
| `GOOGLE_MAPS_API_KEY` (optional) | `@Microsoft.KeyVault(SecretUri=https://VAULT.vault.azure.net/secrets/owl-google-geocoding/)` |
| `GOOGLE_MAPS_DAILY_LIMIT` (optional) | `100` |

Use a Google API restriction for Geocoding and an IP restriction matching the app's outbound addresses. Stable outbound IPs simplify this restriction. Keep the development `local` Spring profile off in this environment. [App Service outbound addresses](https://learn.microsoft.com/en-us/azure/app-service/overview-inbound-outbound-ips)

5. Sign in with Azure CLI, select the intended subscription, and deploy the JAR. Set the resource group and app name in this command. [Deploy a JAR to App Service](https://learn.microsoft.com/en-us/azure/app-service/deploy-zip)

```sh
az webapp deploy --resource-group RESOURCE_GROUP --name APP_NAME --type jar --src-path build/libs/owl-marketplace-2.7.3.jar
```

6. Open `/maps` on the app's HTTPS hostname. The key-free search is always available. With a configured key, **Find address details** should return links for a known address. If the lookup fails, check the Key Vault reference status, Google API restrictions and quotas. Use the versionless secret references above to follow new versions after rotation. App Service can cache a resolved reference for up to 24 hours. [Refresh a Key Vault reference](https://learn.microsoft.com/en-us/azure/app-service/app-service-key-vault-references#understand-rotation)
