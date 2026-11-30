<h1> On the Web Listing (OWL) Marketplace</h1>
<h2>A Pennsylvania State University IST 440W Summer 2022 Capstone Project 
<br>
By Forrest Moulin, Jose Casiano, and Philip Canzian</h2>

> On the Web Listing (OWL) Marketplace is a property listing web application project created 
for Pennsylvania State University's Information Sciences and Technology Integration and
Problem Solving undergraduate course. OWL Marketplace is a fictitious, non-profit
organization, and the application code is open-source, provided under the MIT License. The
source code runs within an Azure App Service while also connecting to an Azure MySQL Database
for flexible server. The map search opens property addresses in Google Maps and can also display Bing imagery.

```diff
+ Project dependencies:
```
<!-- **_Project Dependencies:_**<br> -->
<ul>
  <li> <span style="font-color:#0969DA">Bootstrap CSS framework</span></li>
  <li> Hibernate Object Relational Mapping (ORM) framework</li>
  <li> Java SE 17</li>
  <li> MySQL</li>
  <li> Spring framework - Boot/PetClinic/JPA/Web</li>
  <li> Thymeleaf HTML template engine </li>
</ul>
<br><br>

```diff
+ Cloud Solutions:
```
<!-- **_Cloud solutions:_** -->
<ul>
<li> Azure Database for MySQL flexible server</li>
<li> Azure App Service (Web App)</li>
</ul>
<br><br>
 
## Map search

Open **Find an address on a map** from the home page, or visit `/maps`. Enter an address and select **Open in Google Maps**. This option uses [Google Maps URLs](https://developers.google.com/maps/documentation/urls/get-started) and requires no API key.

To try the map page locally with Java 17 and a temporary H2 database, run the following command and open `localhost:8080/maps` in your browser.

```sh
sh gradlew bootRun --args='--spring.datasource.url=jdbc:h2:mem:owl;MODE=MySQL --spring.datasource.username=sa --spring.datasource.password= --spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect'
```

### Optional Bing imagery

For an existing Bing Maps Enterprise account, set `BING_MAPS_KEY` in the server environment and restart the app. On Azure App Service, use an app setting or Key Vault reference. The map page then offers aerial and Streetside images. Spring fetches each image over HTTPS and sends the image bytes to the browser. Keep the credential out of source files and templates.

`BING_MAPS_DAILY_LIMIT` defaults to 100 upstream requests per running instance per UTC day. Failed attempts count toward that limit. Restarting the process resets its counter. Set it to 0 to disable Bing imagery. Google Maps search remains available independently.

Microsoft retired the free Bing Maps API. Existing Enterprise customers can use this imagery service through June 30, 2028. [Bing Maps imagery availability](https://learn.microsoft.com/en-us/bingmaps/rest-services/imagery/get-a-static-map)

Link to the PowerPoint file online: 
<a href="https://github.com/ffm5113/java-spring-tl-owl-marketplace/blob/master/8.6.22%20Final%20Project%20PTT%20-%20Group%207.pptx">
PPT Presentation - OWL Marketplace</a>
<br>
  
Link to the written report (PDF):
<a href="https://github.com/ffm5113/java-spring-tl-owl-marketplace/blob/master/8.6.22%20Final%20Project%20Report.pdf">
PDF Report - OWL Marketplace</a>
<br>

Main source code:
<a href="https://github.com/ffm5113/java-spring-tl-owl-marketplace/tree/master/src/main">
  Source Code - OWL Marketplace</a>
<br><br>  
***This repository was made for academic purposes only as part of a capstone course project.***<br>
Copyright (c) 2022 Forrest Moulin, Jose Casiano, Philip Canzian
