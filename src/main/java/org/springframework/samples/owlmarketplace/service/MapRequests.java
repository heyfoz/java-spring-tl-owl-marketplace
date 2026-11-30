package org.springframework.samples.owlmarketplace.service;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequest;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.server.ResponseStatusException;

/** Each provider has an independent request budget. */
final class MapRequests {

	private final int dailyLimit;

	private final Clock clock;

	private final ClientHttpRequestFactory factory;

	private LocalDate usageDate;

	private int requestsToday;

	MapRequests(int dailyLimit) {
		this(dailyLimit, Clock.systemUTC(), requestFactory());
	}

	MapRequests(int dailyLimit, Clock clock, ClientHttpRequestFactory factory) {
		this.dailyLimit = dailyLimit;
		this.clock = clock;
		this.factory = factory;
	}

	boolean enabled() {
		return this.dailyLimit > 0;
	}

	synchronized ClientHttpRequest get(URI uri, String limitMessage) throws IOException {
		LocalDate today = LocalDate.now(this.clock);
		if (!today.equals(this.usageDate)) {
			this.usageDate = today;
			this.requestsToday = 0;
		}
		if (this.requestsToday >= this.dailyLimit) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, limitMessage);
		}
		this.requestsToday++;
		return this.factory.createRequest(uri, HttpMethod.GET);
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

}
