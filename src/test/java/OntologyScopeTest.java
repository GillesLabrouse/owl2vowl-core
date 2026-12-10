import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.gov.innovazione.owl2vowl.Owl2Vowl;
import org.junit.Test;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;

import static org.junit.Assert.*;

public class OntologyScopeTest {
    @Test
    public void exportsIndividualsAndAnnotationsOnlyFromTheImportsClosure() throws Exception {
        OWLOntologyManager manager = OWLManager.createOWLOntologyManager();
        OWLDataFactory factory = manager.getOWLDataFactory();
        IRI rootIri = IRI.create("https://example.org/root");
        IRI directIri = IRI.create("https://example.org/direct");
        IRI nestedIri = IRI.create("https://example.org/nested");
        OWLOntology root = manager.createOntology(rootIri);
        OWLOntology direct = manager.createOntology(directIri);
        OWLOntology nested = manager.createOntology(nestedIri);
        OWLOntology unrelated = manager.createOntology(IRI.create("https://example.org/unrelated"));
        manager.applyChange(new AddImport(direct, factory.getOWLImportsDeclaration(nestedIri)));
        manager.applyChange(new AddImport(root, factory.getOWLImportsDeclaration(directIri)));

        OWLClass person = factory.getOWLClass(IRI.create(rootIri + "#Person"));
        OWLNamedIndividual included = factory.getOWLNamedIndividual(IRI.create(nestedIri + "#Alice"));
        OWLNamedIndividual excluded = factory.getOWLNamedIndividual(IRI.create("https://example.org/other#Bob"));
        manager.addAxiom(root, factory.getOWLDeclarationAxiom(person));
        manager.addAxiom(nested, factory.getOWLClassAssertionAxiom(person, included));
        manager.addAxiom(unrelated, factory.getOWLClassAssertionAxiom(person, excluded));
        manager.addAxiom(direct, factory.getOWLAnnotationAssertionAxiom(
                factory.getRDFSLabel(), person.getIRI(), factory.getOWLLiteral("Person", "en")));
        manager.addAxiom(nested, factory.getOWLAnnotationAssertionAxiom(
                factory.getRDFSLabel(), included.getIRI(), factory.getOWLLiteral("Alice", "en")));
        for (IRI subject : new IRI[]{person.getIRI(), included.getIRI()}) {
            manager.addAxiom(unrelated, factory.getOWLAnnotationAssertionAxiom(
                    factory.getRDFSLabel(), subject, factory.getOWLLiteral("Unrelated label", "fr")));
        }

        JsonNode graph = new ObjectMapper().readTree(new Owl2Vowl(root).getJsonAsString());
        JsonNode personNode = null;
        for (JsonNode node : graph.path("classAttribute")) {
            if (person.getIRI().toString().equals(node.path("iri").asText())) personNode = node;
        }
        assertNotNull(personNode);
        assertEquals("Person", personNode.path("label").path("en").asText());
        assertFalse(personNode.path("label").has("fr"));
        JsonNode individuals = personNode.path("individuals");
        assertEquals(1, individuals.size());
        assertEquals(included.getIRI().toString(), individuals.get(0).path("iri").asText());
        assertEquals("Alice", individuals.get(0).path("labels").path("en").asText());
        assertFalse(individuals.get(0).path("labels").has("fr"));
        assertEquals(4, manager.ontologies().count());
    }
}
