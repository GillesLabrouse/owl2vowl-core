import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.gov.innovazione.owl2vowl.Owl2Vowl;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.semanticweb.owlapi.model.IRI;

import static org.junit.Assert.*;

public class OntologyLoadingTest {
    @Rule public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test public void readsOriginalEncodingAndLeavesCallerStreamsOpen() throws Exception {
        String header = "<?xml version='1.0' encoding='UTF-16'?>"
                + "<rdf:RDF xmlns:rdf='http://www.w3.org/1999/02/22-rdf-syntax-ns#' "
                + "xmlns:owl='http://www.w3.org/2002/07/owl#' xmlns:rdfs='http://www.w3.org/2000/01/rdf-schema#'>";
        TrackingStream imported = new TrackingStream(header + "<owl:Ontology rdf:about='urn:test:import'/>"
                + "<owl:Class rdf:about='urn:test:import:External'/></rdf:RDF>");
        TrackingStream main = new TrackingStream(header + "<owl:Ontology rdf:about='urn:test:main'>"
                + "<owl:imports rdf:resource='urn:test:import'/></owl:Ontology>"
                + "<owl:Class rdf:about='urn:test:main:Turbine'><rdfs:label xml:lang='fr'>Éolienne</rdfs:label>"
                + "</owl:Class></rdf:RDF>");
        String output = new Owl2Vowl(main, Collections.singletonList(imported)).getJsonAsString();
        JsonNode classes = new ObjectMapper().readTree(output).path("classAttribute");
        boolean labelFound = false;
        boolean importFound = false;
        for (JsonNode node : classes) {
            labelFound |= "Éolienne".equals(node.path("label").path("fr").asText());
            importFound |= "urn:test:import:External".equals(node.path("iri").asText());
        }
        assertTrue("Preserve the UTF-16 label", labelFound);
        assertTrue("Preserve the imported class", importFound);
        assertFalse(main.closed);
        assertFalse(imported.closed);
    }

    @Test public void reportsStreamReadFailure() {
        InputStream broken = new InputStream() {
            @Override public int read() throws IOException {
                throw new IOException("Input read failed");
            }
        };
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> new Owl2Vowl(broken).getJsonAsString());
        assertTrue(hasCause(failure, IOException.class));
    }

    @Test public void reportsUnavailableDocument() {
        IRI absent = IRI.create(temporaryFolder.getRoot().toPath().resolve("missing.owl").toUri());
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> new Owl2Vowl(absent).getJsonAsString());
        assertTrue(hasCause(failure, IOException.class));
    }

    private static boolean hasCause(Throwable failure, Class<? extends Throwable> type) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (type.isInstance(cause)) return true;
        }
        return false;
    }

    private static final class TrackingStream extends ByteArrayInputStream {
        boolean closed;

        TrackingStream(String xml) {
            super(xml.getBytes(StandardCharsets.UTF_16));
        }

        @Override public void close() {
            closed = true;
        }
    }
}
