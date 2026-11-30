package org.springframework.samples.owlmarketplace.service;

import java.io.IOException;
import java.time.Clock;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.samples.owlmarketplace.controller.MapController;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MapController.class)
class MapSearchTests {

	private static final byte[] JPEG = { (byte) 0xff, (byte) 0xd8, (byte) 0xff, (byte) 0xd9 };

	@Autowired
	private MockMvc mvc;

	@MockBean
	private BingMaps bing;

	@Test
	void searchWorksWithNoKeyAtBothAddresses() throws Exception {
		for (String path : new String[] { "/maps", "/showBingMapsSearch" }) {
			this.mvc.perform(get(path)).andExpect(status().isOk())
					.andExpect(content().string(containsString("Open in Google Maps")))
					.andExpect(content().string(not(containsString("Show Streetside image"))));
		}
		this.mvc.perform(post("/maps").param("query", "São Paulo & #7")).andExpect(status().isSeeOther())
				.andExpect(header().string("Location",
						"https://www.google.com/maps/search/?api=1&query=S%C3%A3o%20Paulo%20%26%20%237"));
	}

	@Test
	void configuredSearchDisplaysOnlyTheReturnedImage() throws Exception {
		when(this.bing.isConfigured()).thenReturn(true);
		when(this.bing.image("aerial", "State College", 1)).thenReturn(JPEG);
		this.mvc.perform(post("/maps").param("query", "State College").param("view", "aerial"))
				.andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
				.andExpect(content().string(containsString("data:image/jpeg;base64,/9j/2Q==")))
				.andExpect(content().string(not(containsString("virtualearth"))))
				.andExpect(content().string(not(containsString("key="))));
	}

	@Test
	void bingRequestsEncodeTheAddressAndLimitPaidCalls() {
		BingMaps client = new BingMaps("test-only", 1, Clock.systemUTC(), (uri, method) -> {
			assertThat(method).isEqualTo(HttpMethod.GET);
			assertThat(uri.getHost()).isEqualTo("dev.virtualearth.net");
			assertThat(uri.getScheme()).isEqualTo("https");
			assertThat(uri.getRawPath()).endsWith("/Streetside/10%20A%2FB%20%26%20%237");
			assertThat(uri.getRawQuery()).contains("key=test-only").contains("zoomLevel=0");
			MockClientHttpRequest request = new MockClientHttpRequest(method, uri);
			MockClientHttpResponse response = new MockClientHttpResponse(JPEG, HttpStatus.OK);
			response.getHeaders().setContentType(MediaType.IMAGE_JPEG);
			request.setResponse(response);
			return request;
		});
		assertThat(client.image("streetside", "10 A/B & #7", 0)).isEqualTo(JPEG);
		assertThat(assertThrows(ResponseStatusException.class, () -> client.image("aerial", "Paris", 1)).getStatus())
				.isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
	}

	@Test
	void errorsDoNotDiscloseProviderUrlsOrKeys() {
		BingMaps client = new BingMaps("test-only", 1, Clock.systemUTC(), (uri, method) -> {
			throw new IOException(uri.toString());
		});
		ResponseStatusException failure = assertThrows(ResponseStatusException.class,
				() -> client.image("aerial", "London", 3));
		assertThat(failure.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
		assertThat(failure.getMessage()).doesNotContain("test-only", "virtualearth");
		assertThat(failure.getCause()).isNull();
	}

	@Test
	void disabledAndInvalidRequestsNeverReachBing() {
		BingMaps client = new BingMaps("", 100, Clock.systemUTC(), (uri, method) -> {
			throw new AssertionError("Unexpected network call");
		});
		assertThat(
				assertThrows(ResponseStatusException.class, () -> client.image("streetside", "Paris", 0)).getStatus())
						.isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
		assertThat(assertThrows(ResponseStatusException.class, () -> client.image("unknown", "Paris", 0)).getStatus())
				.isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(assertThrows(ResponseStatusException.class, () -> client.image("aerial", "Paris", 21)).getStatus())
				.isEqualTo(HttpStatus.BAD_REQUEST);
	}

}
