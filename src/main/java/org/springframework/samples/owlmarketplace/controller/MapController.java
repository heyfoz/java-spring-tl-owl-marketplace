package org.springframework.samples.owlmarketplace.controller;

import java.util.Base64;
import javax.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.samples.owlmarketplace.service.BingMaps;
import org.springframework.samples.owlmarketplace.service.GoogleGeocoding;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

@Controller
public class MapController {

	private final BingMaps bing;

	private final GoogleGeocoding google;

	public MapController(BingMaps bing, GoogleGeocoding google) {
		this.google = google;
		this.bing = bing;
	}

	@ModelAttribute("bingEnabled")
	boolean bingEnabled() {
		return this.bing.isConfigured();
	}

	@ModelAttribute("googleEnabled")
	boolean googleEnabled() {
		return this.google.isConfigured();
	}

	@GetMapping({ "/maps", "/showBingMapsSearch" })
	public String search(Model model) {
		model.addAttribute("zoom", 1);
		return "map_search";
	}

	@PostMapping("/maps")
	public String lookup(@RequestParam String query, @RequestParam(defaultValue = "google") String view,
			@RequestParam(defaultValue = "1") int zoom, Model model, HttpServletResponse response) {
		String address = query.trim();
		model.addAttribute("query", address);
		model.addAttribute("zoom", zoom);
		response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
		try {
			if (address.isEmpty() || address.length() > 250 || address.chars().anyMatch(Character::isISOControl)) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter an address of up to 250 characters.");
			}
			if ("google".equals(view)) {
				String url = UriComponentsBuilder.fromUriString("https://www.google.com/maps/search/")
						.queryParam("api", 1).queryParam("query", "{address}").encode().buildAndExpand(address)
						.toUriString();
				response.setStatus(HttpStatus.SEE_OTHER.value());
				response.setHeader(HttpHeaders.LOCATION, url);
				return null;
			}
			if ("lookup".equals(view)) {
				model.addAttribute("matches", this.google.lookup(address));
				return "map_search";
			}
			byte[] image = this.bing.image(view, address, zoom);
			model.addAttribute("image", "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(image));
			model.addAttribute("caption", "aerial".equals(view) ? "Aerial map" : "Streetside image");
		}
		catch (ResponseStatusException ex) {
			response.setStatus(ex.getStatus().value());
			model.addAttribute("mapError", ex.getReason());
		}
		return "map_search";
	}

}
