package pt.ist.socialsoftware.mono2micro.scripts;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

/** The way to the Python {@code scripts} service: its address, and a request to it. What is requested belongs to the class that needs it. */
@Service
public class ScriptsService {
	private final String address;

	public ScriptsService(@Value("${scripts.address}") String address) {
		this.address = address;
	}

	/** Asks for {@code path}, with its placeholders filled in order from {@code pathVariables}, and answers with the body. */
	public String get(String path, Object... pathVariables) {
		return WebClient.create(address)
				.get()
				.uri(path, pathVariables)
				.retrieve()
				.onStatus(HttpStatus::isError, clientResponse -> {
					throw new RuntimeException("Error Code:" + clientResponse.statusCode());
				})
				.bodyToMono(String.class)
				.block();
	}
}
