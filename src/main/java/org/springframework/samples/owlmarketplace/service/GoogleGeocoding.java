package org.springframework.samples.owlmarketplace.service;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequest;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class GoogleGeocoding {

	private final String key;

	private final MapRequests requests;

	private final ObjectMapper json;

	@Autowired
	public GoogleGeocoding(@Value("${GOOGLE_MAPS_API_KEY:}") String key,
			@Value("${GOOGLE_MAPS_DAILY_LIMIT:100}") int dailyLimit, ObjectMapper json) {
		this(key, new MapRequests(dailyLimit), json);
	}

	GoogleGeocoding(String key, MapRequests requests, ObjectMapper json) {
		this.key = key.trim();
		this.requests = requests;
		this.json = json;
	}

	public boolean isConfigured() {
		return !this.key.isEmpty() && this.requests.enabled();
	}

	public List<Match> lookup(String address) {
		if (!isConfigured()) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Address lookup is unavailable. You can still open Google Maps.");
		}
		if (".".equals(address) || "..".equals(address)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a street address.");
		}
		URI uri = UriComponentsBuilder.fromUriString("https://geocode.googleapis.com/v4/geocode/address")
				.pathSegment("{address}").encode().buildAndExpand(address).toUri();
		try {
			ClientHttpRequest request = this.requests.get(uri,
					"Today's address lookup limit has been reached. You can still open Google Maps.");
			request.getHeaders().set("X-Goog-Api-Key", this.key);
			request.getHeaders().set("X-Goog-FieldMask", "results.formattedAddress,results.placeId,results.location");
			try (ClientHttpResponse response = request.execute()) {
				if (response.getRawStatusCode() != 200) {
					throw unavailable();
				}
				JsonNode body = this.json.readTree(response.getBody());
				if (body == null || !body.isObject()) {
					throw unavailable();
				}
				List<Match> matches = new ArrayList<>();
				for (JsonNode row : body.path("results")) {
					String label = row.path("formattedAddress").asText("");
					String id = row.path("placeId").asText("");
					if (!label.isEmpty() && !id.isEmpty()) {
						matches.add(new Match(label, id, row.path("location")));
					}
					if (matches.size() == 3) {
						break;
					}
				}
				return matches;
			}
		}
		catch (IOException ex) {
			throw unavailable();
		}
	}

	private static ResponseStatusException unavailable() {
		return new ResponseStatusException(HttpStatus.BAD_GATEWAY,
				"Google could not complete the lookup. You can still open Google Maps.");
	}

	public static final class Match {

		private final String address;

		private final String placeId;

		private final String viewpoint;

		Match(String address, String placeId, JsonNode location) {
			this.address = address;
			this.placeId = placeId;
			JsonNode latitude = location.path("latitude");
			JsonNode longitude = location.path("longitude");
			this.viewpoint = latitude.isNumber() && longitude.isNumber() ? latitude.asText() + "," + longitude.asText()
					: null;
		}

		public String getAddress() {
			return this.address;
		}

		public String getPlaceId() {
			return this.placeId;
		}

		public String getViewpoint() {
			return this.viewpoint;
		}

	}

}
