package it.gov.innovazione.owl2vowl.converter;


import org.apache.commons.io.ByteOrderMark;
import org.apache.commons.io.input.BOMInputStream;
import org.apache.commons.io.input.CloseShieldInputStream;
import org.apache.commons.io.input.ReaderInputStream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.semanticweb.owlapi.model.MissingImportHandlingStrategy;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;

import java.util.Collection;
import java.util.Collections;
import org.semanticweb.owlapi.apibinding.OWLManager;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 *
 */
public class InputStreamConverter extends AbstractConverter {
	protected InputStream mainOntology;
	protected Collection<InputStream> depdencyOntologies;
	private static final Logger logger = LogManager.getLogger(InputStreamConverter.class);
	public boolean ontologyHasMissingImports() {
		return missingImports;
	}
	public void setOntologyHasMissingImports(boolean val) {
		missingImports=val;
	}
	
	public InputStreamConverter(InputStream ontology) {
		this(ontology, Collections.emptyList());
	}

	public InputStreamConverter(InputStream ontology, Collection<InputStream> necessaryExternals) {
		mainOntology = ontology;
		depdencyOntologies = Collections.unmodifiableCollection(necessaryExternals);
	}

	// OWLAPI 5 reads text streams as UTF-8. Preserve binary formats and only
	// transcode text explicitly marked with a UTF-16 or UTF-32 byte order mark.
	private InputStream documentStream(InputStream input) throws OWLOntologyCreationException {
		try {
			BOMInputStream stream = BOMInputStream.builder().setInputStream(CloseShieldInputStream.wrap(input))
					.setByteOrderMarks(ByteOrderMark.UTF_32BE, ByteOrderMark.UTF_32LE,
							ByteOrderMark.UTF_16BE, ByteOrderMark.UTF_16LE).get();
			String charset = stream.getBOMCharsetName();
			if (charset == null) {
				return stream;
			}
			return ReaderInputStream.builder().setReader(new InputStreamReader(stream, charset))
					.setCharset(StandardCharsets.UTF_8).get();
		} catch (IOException e) {
			throw new OWLOntologyCreationException(e);
		}
	}
	
	@Override
	protected void loadOntology() throws OWLOntologyCreationException {
		logger.info("Converting input streams...");
		this.setOntologyHasMissingImports(false);
		manager = OWLManager.createOWLOntologyManager();

		for (InputStream dependency : depdencyOntologies) {
			manager.loadOntologyFromOntologyDocument(documentStream(dependency));
		}
		try {
			this.addLoadingInfo("* Parsing ontology with OWL API ");
			this.setCurrentlyLoadingFlag("* Parsing ontology with OWL API ",true);
			missingListener=new OWLAPI_MissingImportsListener(this);
			manager.addMissingImportListener(missingListener);
			manager.getOntologyConfigurator().setMissingImportHandlingStrategy(MissingImportHandlingStrategy.SILENT);
			ontology = manager.loadOntologyFromOntologyDocument(documentStream(mainOntology));
			this.addLoadingInfoToParentLine("... done " );
			this.setCurrentlyLoadingFlag(false);
			
			if (this.ontologyHasMissingImports()==true) {
				this.addLoadingInfoToLine("* Parsing ontology with OWL API ","<span style='color:yellow;'>(with warnings)</span>" );
			}
		} catch (OWLOntologyCreationException | RuntimeException e) {
			this.setCurrentlyLoadingFlag(false);
			this.addLoadingInfoToLine("* Parsing ontology with OWL API ","... <span style='color:red;'>failed</span>" );
			this.addLoadingInfo("\n <span style='color:red;'>Loading process failed:</span> \n"+msgForWebVOWL(e.getMessage()));
			throw e;
		}
		
		loadedOntologyPath = "file upload";
		String logOntoName;
		if (!ontology.isAnonymous()) {
			logOntoName = ontology.getOntologyID().getOntologyIRI().get().toString();
		} else {
			logOntoName = "Anonymous";
			logger.info("Ontology IRI is anonymous. Use loaded URI/IRI instead.");
		}
		logger.info("Ontologies loaded! Main Ontology: " + logOntoName);
	}
}
