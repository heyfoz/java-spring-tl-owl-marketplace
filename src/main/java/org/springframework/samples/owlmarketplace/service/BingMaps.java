package org.springframework.samples.owlmarketplace.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class BingMaps {

	private final String key;

	private final int dailyLimit;

	private final Clock clock;

	private final ClientHttpRequestFactory requests;

	private LocalDate usageDate;

	private int requestsToday;

	@Autowired
	public BingMaps(@Value("${BING_MAPS_KEY:}") String key, @Value("${BING_MAPS_DAILY_LIMIT:100}") int dailyLimit) {
		this(key, dailyLimit, Clock.systemUTC(), requestFactory());
	}

	BingMaps(String key, int dailyLimit, Clock clock, ClientHttpRequestFactory requests) {
		this.key = key.trim();
		this.dailyLimit = dailyLimit;
		this.clock = clock;
		this.requests = requests;
	}

	private static ClientHttpRequestFactory requestFactory() {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory() {
			@Override
			protected void prepareConnection(HttpURLConnection connection, String method) throws IOException {
				super.prepareConnection(connection, method);
				connection.setInstanceFollowRedirects(false);
			}
		};
		factory.setConnectTimeout(3000);
		factory.setReadTimeout(5000);
		return factory;
	}

	public boolean isConfigured() {
		return !this.key.isEmpty() && this.dailyLimit > 0;
	}

	public byte[] image(String view, String address, int zoom) {
		if (!"streetside".equals(view) && !"aerial".equals(view)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a map view.");
		}
		if (zoom < 0 || zoom > 20 || ".".equals(address) || "..".equals(address)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Enter an address and a zoom level from 0 to 20.");
		}
		if (!isConfigured()) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Bing imagery is unavailable. You can open this address in Google Maps.");
		}
		String imagery = "streetside".equals(view) ? "Streetside" : "AerialWithLabels";
		URI uri = UriComponentsBuilder.fromUriString("https://dev.virtualearth.net/REST/v1/Imagery/Map")
				.pathSegment(imagery, "{address}").queryParam("zoomLevel", zoom).queryParam("mapSize", "450,300")
				.queryParam("format", "jpeg").queryParam("key", "{key}").encode().buildAndExpand(address, this.key)
				.toUri();
		reserveRequest();
		try (ClientHttpResponse response = this.requests.createRequest(uri, HttpMethod.GET).execute()) {
			if (response.getRawStatusCode() == 404) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No Bing image was found for that address.");
			}
			if (response.getRawStatusCode() != 200
					|| !"image/jpeg".equalsIgnoreCase(response.getHeaders().getFirst("Content-Type"))) {
				throw unavailable();
			}
			try (InputStream body = response.getBody()) {
				ByteArrayOutputStream image = new ByteArrayOutputStream();
				byte[] buffer = new byte[8192];
				int count;
				while ((count = body.read(buffer)) != -1) {
					if (image.size() + count > 2 * 1024 * 1024) {
						throw unavailable();
					}
					image.write(buffer, 0, count);
				}
				byte[] bytes = image.toByteArray();
				if (bytes.length < 3 || bytes[0] != (byte) 0xff || bytes[1] != (byte) 0xd8 || bytes[2] != (byte) 0xff) {
					throw unavailable();
				}
				return bytes;
			}
		}
		catch (IOException ex) {
			// Upstream exceptions can contain the authenticated request URL.
			throw unavailable();
		}
	}

	private synchronized void reserveRequest() {
		LocalDate today = LocalDate.now(this.clock);
		if (!today.equals(this.usageDate)) {
			this.usageDate = today;
			this.requestsToday = 0;
		}
		if (this.requestsToday >= this.dailyLimit) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
					"Today's Bing image limit has been reached. You can open this address in Google Maps.");
		}
		this.requestsToday++;
	}

	private static ResponseStatusException unavailable() {
		return new ResponseStatusException(HttpStatus.BAD_GATEWAY,
				"Bing could not return an image. You can open this address in Google Maps.");
	}

}
