package com.demo.coffee;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CoffeeBaristaApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoads() {
	}

	@Test
	void recommendTextEndpointWorks() throws Exception {
		mockMvc.perform(get("/coffee").param("mood", "sleepy").param("temperature", "hot"))
				.andExpect(status().isOk())
				.andExpect(content().string(org.hamcrest.Matchers.containsString("Ingredients:")));
	}

	@Test
	void customBrewEndpointReturnsStructuredRecipe() throws Exception {
		mockMvc.perform(post("/coffee/brew")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "mood": "focused",
								  "temperature": "hot",
								  "strength": "double",
								  "milk": "oat",
								  "vibe": "rainy",
								  "notes": "extra cinnamon"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").isNotEmpty())
				.andExpect(jsonPath("$.ingredients").isArray())
				.andExpect(jsonPath("$.steps").isArray())
				.andExpect(jsonPath("$.temperatureServed").value("Hot"));
	}

	@Test
	void baristaChatEndpointReplies() throws Exception {
		mockMvc.perform(post("/coffee/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "message": "What snack pairs best with this?",
								  "currentCoffee": "Kodaikanal Cinnamon Cortado",
								  "history": []
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.reply").isNotEmpty());
	}

	@Test
	void menuSpecialsEndpointReturnsSixItems() throws Exception {
		mockMvc.perform(get("/coffee/menu"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(6));
	}
}
