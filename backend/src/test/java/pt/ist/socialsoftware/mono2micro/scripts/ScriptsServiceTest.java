package pt.ist.socialsoftware.mono2micro.scripts;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A request to the Python service, against a local HTTP server that answers with the path it was asked. */
public class ScriptsServiceTest {

	private HttpServer server;
	private int status = 200;
	private ScriptsService scriptsService;

	@BeforeEach
	public void startServer() throws IOException {
		server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.createContext("/", exchange -> {
			byte[] path = exchange.getRequestURI().getPath().getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(status, path.length);
			exchange.getResponseBody().write(path);
			exchange.close();
		});
		server.start();
		scriptsService = new ScriptsService("http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort());
	}

	@AfterEach
	public void stopServer() {
		server.stop(0);
	}

	@Test
	public void thePathIsFilledWithItsVariablesInOrder() {
		assertThat(scriptsService.get("/scipy/{matrix}/{linkageType}/cut", "similarity,100,0", "average")).isEqualTo("/scipy/similarity,100,0/average/cut");
	}

	@Test
	public void anErrorStatusFailsTheCall() {
		status = 500;

		assertThatThrownBy(() -> scriptsService.get("/scipy")).hasMessageContaining("Error Code:500");
	}
}
