package org.springframework.samples.owlmarketplace;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;

/**
 * OWl Marketplace Application
 *
 * @author Forrest Moulin
 *
 */
@SpringBootApplication(exclude = SecurityAutoConfiguration.class)
public class Ist440WOwlMarketplace {

	public static void main(String[] args) {
		SpringApplication.run(Ist440WOwlMarketplace.class, args);
	}

}
