import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.gov.innovazione.owl2vowl.Owl2Vowl;
import org.junit.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.formats.DLSyntaxDocumentFormat;
import org.semanticweb.owlapi.model.*;

import static org.junit.Assert.*;

public class ConversionLifecycleTest {
    @Test
    public void repeatedReadsReturnTheCompletedGraphForANonPrefixFormat() throws Exception {
        OWLOntologyManager manager = OWLManager.createOWLOntologyManager();
        OWLOntology root = manager.createOntology(IRI.create("urn:test:root"));
        manager.setOntologyFormat(root, new DLSyntaxDocumentFormat());
        OWLDataFactory factory = manager.getOWLDataFactory();
        IRI entity = IRI.create("urn:test:root#Term");
        manager.addAxiom(root, factory.getOWLDeclarationAxiom(factory.getOWLClass(entity)));
        Owl2Vowl converter = new Owl2Vowl(root);
        String first = converter.getJsonAsString();
        JsonNode graph = new ObjectMapper().readTree(first);
        assertTrue(graph.path("classAttribute").findValuesAsText("iri").contains(entity.toString()));
        assertFalse(converter.getLoadingMsg().contains("failed"));
        assertEquals(first, converter.getJsonAsString());
        assertSame(manager, root.getOWLOntologyManager());
    }
}
