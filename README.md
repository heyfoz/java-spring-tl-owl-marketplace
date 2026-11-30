<h1><img src="src/main/resources/static/images/owl-mark.svg" width="38" height="38" alt=""> OWL Marketplace</h1>

On the Web Listing (OWL) Marketplace is a Java property-listing application with address search, saved listings, and customer accounts.

**Project credit.** Forrest Moulin adapted this edition from the summer 2022 Penn State IST 440W capstone that **Forrest Moulin, Jose Casiano, and Philip Canzian** built together as Group 7. The original team designed the fictitious marketplace as part of IST Integration and Problem Solving. Forrest later extended the project with Azure hosting, MySQL Flexible Server, and a Bing Maps demonstration. This adaptation adds Google Maps address lookup, server-side key handling, and a redesigned home page, search page, and owl logo. The original report and presentation document the team's work. [Final project report (PDF)](docs/capstone/8.6.22%20Final%20Project%20Report.pdf) · [Final presentation (PowerPoint)](docs/capstone/8.6.22%20Final%20Project%20PTT%20-%20Group%207.pptx)

## Run locally

Install a Java 17 JDK and run the following command from the repository root. The `local` Spring profile defaults to a temporary H2 database in MySQL compatibility mode. With H2, accounts and saved listings last for the lifetime of the process. Use a shell without production `SPRING_DATASOURCE_*` overrides for this demo.

| Platform | Start OWL |
| --- | --- |
| macOS or Linux | `./gradlew bootRun --args='--spring.profiles.active=local'` |
| Windows PowerShell | `.\gradlew.bat bootRun --args="--spring.profiles.active=local"` |

Open **localhost:8080** for the home page or **localhost:8080/maps** for address search. **Open in Google Maps** works immediately without credentials. Stop the app with Ctrl+C.

## How the build works

The Gradle wrapper (`gradlew` and `gradlew.bat`) downloads the project's pinned Gradle version on its first run. A JDK and internet access for the initial dependency download are sufficient. `build.gradle` declares dependencies and Spring Boot tasks. `settings.gradle` sets the project name. `gradle/wrapper/gradle-wrapper.properties` selects the Gradle distribution. The original Maven build files remain in the repository. The commands in this guide use Gradle.

| Task | Purpose |
| --- | --- |
| `./gradlew test` | Run the JUnit tests. The map tests use simulated provider responses and consume no API quota. |
| `./gradlew bootRun` | Launch Spring Boot from source. Add the local profile for development or supply your database settings. |
| `./gradlew bootJar` | Build the executable application and its dependencies into `build/libs/owl-marketplace-2.7.3.jar`. |
| `./gradlew clean build` | Remove previous build outputs, compile the app, run tests, and package the JARs. Use the executable JAR for deployment. The `-plain.jar` omits the runtime dependencies. |

Use `.\gradlew.bat` in PowerShell for the same tasks. To run the packaged app locally, use `java -jar build/libs/owl-marketplace-2.7.3.jar --spring.profiles.active=local`. [Gradle wrapper guide](https://docs.gradle.org/7.5.1/userguide/gradle_wrapper.html)

## How OWL handles a request

Spring MVC controllers receive form submissions. Thymeleaf renders HTML on the server. Spring Data JPA repositories and Hibernate persist customers, listings, and searches in the configured database. The map lookup has its own path and does not store the submitted address or Google response in the database.

| Directory | What lives there |
| --- | --- |
| `src/main/java/org/springframework/samples/owlmarketplace/` | MVC controllers, services, JPA models, and repositories |
| `src/main/resources/templates/` | Thymeleaf pages and shared navigation |
| `src/main/resources/static/` | The owl artwork, fonts, neighborhood illustration, and stylesheet |
| `src/test/` | Tests for map requests, credentials, limits, and rendered results |
| `docs/capstone/` | The original team's report and slide deck |

## Google Maps setup

The optional **Find address details** button uses Google's Geocoding API v4. Spring sends the address to Google over HTTPS and authenticates with the `X-Goog-Api-Key` header. OWL shows up to three matching addresses, each with a map and directions link. Matches with coordinates also offer Street View, subject to imagery availability. Browser links contain public location data. The key stays on the server. The **Open in Google Maps** button continues to work if a lookup fails. [Geocoding API v4](https://developers.google.com/maps/documentation/geocoding/start-v4) · [Google Maps URLs](https://developers.google.com/maps/documentation/urls/get-started)

1. Create a Google Cloud project or select an existing one, enable the **Geocoding API**, and create an API key. Standard keys require a billing-enabled project. Google's getting-started guide also lists its demo-key option for local prototyping. [Google setup guide](https://developers.google.com/maps/documentation/geocoding/start-v4)
2. Use separate development and deployment keys. Restrict each standard key to the Geocoding API. For deployment, apply a server IP restriction covering the app's outbound IP addresses. Set a Google Cloud quota appropriate for the project. [Google key security guidance](https://developers.google.com/maps/api-security-best-practices)
3. Save the development key using the desktop helper below. For deployment, inject the production key into Spring as `GOOGLE_MAPS_API_KEY` from your platform's secret store.

`GOOGLE_MAPS_DAILY_LIMIT` defaults to 100 upstream attempts per app instance per UTC day. Failed attempts count. Restarts reset the in-memory counter, and each replica has its own counter. Set it to `0` to turn off keyed lookups.

### Save a key on your computer

The helper uses **macOS Keychain**, **Windows Credential Manager**, or **Linux Secret Service** directly. On Linux, use a desktop session with an unlocked Secret Service provider such as GNOME Keyring. The helper prompts with input hidden. It passes the key to the local Java process through its environment. The local demo binds to the loopback interface.

**macOS or Linux** with Python 3.9 or later

```sh
python3 -m venv .venv
.venv/bin/python -m pip install keyring==25.7.0
./gradlew bootJar
.venv/bin/python scripts/maps_key.py save
.venv/bin/python scripts/maps_key.py run
```

**Windows PowerShell** with the Python launcher

```powershell
py -3 -m venv .venv
.\.venv\Scripts\python.exe -m pip install keyring==25.7.0
.\gradlew.bat bootJar
.\.venv\Scripts\python.exe scripts\maps_key.py save
.\.venv\Scripts\python.exe scripts\maps_key.py run
```

Use `save` again to replace the local entry. Use `remove` to delete the saved copy from this computer. Restart OWL after changing the key. Revocation of a Google-issued key is managed separately in Google Cloud. [Python keyring](https://keyring.readthedocs.io/en/latest/)

### Servers and development containers

- **Azure App Service.** Use a managed identity and a Key Vault reference for the `GOOGLE_MAPS_API_KEY` app setting. The deployment guide covers the Java runtime, MySQL credentials, and the JAR. [Azure setup for OWL](.azure/README.md)
- **Containers with mounted secrets.** Create the secret using your platform's secret manager. Mount it read-only at `/run/secrets/GOOGLE_MAPS_API_KEY`, readable by the app's user. Set `SPRING_CONFIG_IMPORT=configtree:/run/secrets/` and restart the app. Spring reads the file's contents as the property value. [Spring configuration trees](https://docs.spring.io/spring-boot/docs/2.7.3/reference/html/features.html#features.external-config.files.configtree)
- **VS Code Dev Containers or GitHub Codespaces.** Open the repository in a container. Its Java 17 image runs the tests after creation and selects the local H2 profile. Run `./gradlew bootRun` and open forwarded port 8080. To enable lookup in Codespaces, add a repository-scoped Codespaces secret named `GOOGLE_MAPS_API_KEY` and restart the codespace. Local desktop keychains stay on the host. [Codespaces secrets](https://docs.github.com/en/codespaces/managing-your-codespaces/managing-your-account-specific-secrets-for-github-codespaces)

### Legacy Bing imagery

Existing Bing Maps Enterprise deployments can set `BING_MAPS_KEY` in the server's secret store to enable aerial and Streetside images. `BING_MAPS_DAILY_LIMIT` defaults to 100 attempts per instance per UTC day. Set it to `0` to disable the feature. Free Bing accounts have retired. Microsoft lists June 30, 2028 as the Enterprise retirement date. [Microsoft imagery notice](https://learn.microsoft.com/en-us/bingmaps/rest-services/imagery/get-a-static-map)

## Credits and license

The original project is copyright © 2022 Forrest Moulin, Jose Casiano, and Philip Canzian. The source is available under the [MIT license](LICENSE.txt). The original owl artwork is preserved alongside the adaptation's SVG mark. The neighborhood image is an AI-generated illustration. The bundled typefaces, DM Sans and Instrument Serif, include their font licenses under [static/fonts](src/main/resources/static/fonts).
