import it.gov.innovazione.owl2vowl.converter.OWLAPI_MissingImportsListener;
import it.gov.innovazione.owl2vowl.converter.OntologyConverter;
import org.junit.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.IRI;
import org.semanticweb.owlapi.model.MissingImportEvent;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;

import static org.junit.Assert.*;

public class LoadingMessageTest {
    @Test public void showsMissingImportIriAsTextAndKeepsOriginalIdentifier() throws Exception {
        OntologyConverter converter = new OntologyConverter(OWLManager.createOWLOntologyManager().createOntology());
        OWLAPI_MissingImportsListener listener = new OWLAPI_MissingImportsListener(converter);
        IRI missing = IRI.create("https://example.org/vocabulary?lang=en&version=2");
        listener.importMissing(new MissingImportEvent(missing, new OWLOntologyCreationException("Unavailable")));

        assertTrue(converter.ontologyHasMissingImports());
        assertEquals(Boolean.FALSE, listener.getMissingImportsMap().get(missing.toString()));
        String message = converter.getLoadingInfoString();
        assertTrue(message.contains("https://example.org/vocabulary?lang=en&amp;version=2"));
        assertFalse(message.contains("<a "));
    }

    @Test public void escapesParserMessagesAsTextAndAcceptsMissingMessages() throws Exception {
        OntologyConverter converter = new OntologyConverter(OWLManager.createOWLOntologyManager().createOntology());
        assertEquals("Expected &lt;Class&gt; &amp; a label", converter.msgForWebVOWL("Expected <Class> & a label"));
        assertEquals("", converter.msgForWebVOWL(null));
    }
}
