package pt.ist.socialsoftware.mono2micro.fixtures;

import org.apache.commons.io.IOUtils;
import pt.ist.socialsoftware.mono2micro.fileManager.GridFsService;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * A {@link GridFsService} that keeps its files in memory, by name, for an offline test to hand to the code that reads and writes files. A name
 * holds one file: GridFS would keep two saved under one name, which no code here relies on.
 */
public class InMemoryGridFsService extends GridFsService {

	private final Map<String, byte[]> files = new TreeMap<>();

	public void saveFile(String fileName, String content) {
		files.put(fileName, content.getBytes(StandardCharsets.UTF_8));
	}

	/** The names of the files it holds. */
	public Set<String> fileNames() {
		return files.keySet();
	}

	@Override
	public void saveFile(InputStream fileStream, String fileName) {
		try {
			files.put(fileName, IOUtils.toByteArray(fileStream));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	@Override
	public InputStream getFile(String fileName) throws IOException {
		if (!files.containsKey(fileName))
			throw new NoSuchFileException("No file called: " + fileName);
		return new ByteArrayInputStream(files.get(fileName));
	}

	@Override
	public void replaceFile(InputStream fileStream, String fileName) {
		saveFile(fileStream, fileName);
	}

	@Override
	public void deleteFile(String fileName) {
		files.remove(fileName);
	}

	@Override
	public void deleteFiles(Set<String> fileNames) {
		files.keySet().removeAll(fileNames);
	}
}
