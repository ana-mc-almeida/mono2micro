package pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.editingChain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import pt.ist.socialsoftware.mono2micro.feature.Requirement;
import pt.ist.socialsoftware.mono2micro.feature.Requires;
import pt.ist.socialsoftware.mono2micro.feature.UnavailableFeatureException;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures;
import pt.ist.socialsoftware.mono2micro.fixtures.SoftwareSystemFixtures.Fixture;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.Operation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.OperationRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.algorithms.SciPyOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationRepository;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.formCluster.FormClusterOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.merge.MergeOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.rename.RenameOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.split.SplitOperation;
import pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.transfer.TransferOperation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.domain.AccessesRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.analytical.domain.StructureRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.ClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.domain.PartitionsClusterRepresentation;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.dto.ClusterRepresentationDto;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.repository.ClusterRepresentationRepository;
import pt.ist.socialsoftware.mono2micro.representation.clusterRepresentation.service.ClusterRepresentationService;
import pt.ist.socialsoftware.mono2micro.representation.domain.Representation;
import pt.ist.socialsoftware.mono2micro.similarity.domain.Similarity;
import pt.ist.socialsoftware.mono2micro.similarity.kind.AccessesKind;
import pt.ist.socialsoftware.mono2micro.similarity.repository.SimilarityRepository;
import pt.ist.socialsoftware.mono2micro.softwareSystem.AvailabilityContexts;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static pt.ist.socialsoftware.mono2micro.refactoring.servicesRefactoring.manualEditing.ManualOperationFixture.rename;

/**
 * The editing chain runs an algorithm operation on a Similarity: it saves the output and links it on the operation (D-012, D-016), and refuses an
 * operation the Similarity does not offer before anything is computed (D-003). A representation no operation has as output was collected. A manual
 * operation is offered for its input's kind, and the cards list one entry per chain. What the manual operations do to the chain is
 * {@code ManualOperationCharacterizationTest}'s.
 */
public class EditingChainServiceTest {

	private static final String SIMILARITY = "similarity";

	private final Fixture system = SoftwareSystemFixtures.accessesBased();
	private final Similarity similarity = mock(Similarity.class);
	private final OperationRepository operationRepository = mock(OperationRepository.class);
	private final ClusterRepresentationRepository clusterRepresentationRepository = mock(ClusterRepresentationRepository.class);
	private final ClusterRepresentationService clusterRepresentationService = mock(ClusterRepresentationService.class);
	private final ManualOperationRepository manualOperationRepository = mock(ManualOperationRepository.class);
	private final EditingChainService service = new EditingChainService();

	@BeforeEach
	public void setUp() {
		when(similarity.getId()).thenReturn(SIMILARITY);
		when(similarity.getName()).thenReturn("Accesses");
		when(similarity.getKindName()).thenReturn(AccessesKind.ACCESSES);
		when(similarity.getSoftwareSystem()).thenReturn(system.getSoftwareSystem());

		SimilarityRepository similarityRepository = mock(SimilarityRepository.class);
		when(similarityRepository.getById(SIMILARITY)).thenReturn(similarity);

		service.operationRepository = operationRepository;
		service.similarityRepository = similarityRepository;
		service.representationRepository = SoftwareSystemFixtures.repositoryServing(system);
		service.availabilityContexts = new AvailabilityContexts(service.representationRepository);
		service.clusterRepresentationRepository = clusterRepresentationRepository;
		service.clusterRepresentationService = clusterRepresentationService;
		service.manualOperationRepository = manualOperationRepository;
	}

	@Test
	public void aRunSavesItsOutputAndTheOperationLinkedToIt() throws Exception {
		when(clusterRepresentationRepository.findNamesBySimilarityId(SIMILARITY)).thenReturn(Collections.emptySet());
		SciPyOperation operation = cutWithoutPython();

		ClusterRepresentation output = service.runAlgorithmOperation(SIMILARITY, operation);

		ArgumentCaptor<Operation> saved = ArgumentCaptor.forClass(Operation.class);
		verify(operationRepository).save(saved.capture());
		assertThat(saved.getValue()).isSameAs(operation);
		assertThat(operation.getOutput()).isSameAs(output);
		assertThat(operation.getSimilarity()).isSameAs(similarity);
		assertThat(output.getSimilarity()).isSameAs(similarity);
	}

	@Test
	public void anOutputIsNamedApartFromTheSimilaritysOthers() throws Exception {
		when(clusterRepresentationRepository.findNamesBySimilarityId(SIMILARITY)).thenReturn(new HashSet<>(Arrays.asList("Accesses N3", "Accesses N3(2)")));

		assertThat(service.runAlgorithmOperation(SIMILARITY, cutWithoutPython()).getName()).isEqualTo("Accesses N3(3)");
	}

	@Test
	public void anOperationTheSimilarityDoesNotOfferIsRefusedBeforeItRuns() {
		assertThatThrownBy(() -> service.runAlgorithmOperation(SIMILARITY, notOffered()))
				.isInstanceOf(UnavailableFeatureException.class)
				.hasMessageContaining("requires a Structure representation");
		verify(operationRepository, never()).save(any());
	}

	/** A recommendation saves its candidates through {@code run}, on a Similarity it may have just built: the check holds there too. */
	@Test
	public void aDirectRunIsCheckedToo() {
		assertThatThrownBy(() -> service.run(notOffered(), similarity))
				.isInstanceOf(UnavailableFeatureException.class)
				.hasMessageContaining("requires a Structure representation");
		verify(operationRepository, never()).save(any());
	}

	/** A recommendation's new candidate Similarity is not in storage when it runs; the check reads its software system from it, not by its id. */
	@Test
	public void aSimilarityNotYetSavedCanRun() throws Exception {
		Similarity unsaved = mock(Similarity.class);
		when(unsaved.getId()).thenReturn("not-saved-yet");
		when(unsaved.getName()).thenReturn("Accesses");
		when(unsaved.getKindName()).thenReturn(AccessesKind.ACCESSES);
		when(unsaved.getSoftwareSystem()).thenReturn(system.getSoftwareSystem());
		when(clusterRepresentationRepository.findNamesBySimilarityId("not-saved-yet")).thenReturn(Collections.emptySet());

		ClusterRepresentation output = service.run(cutWithoutPython(), unsaved);

		assertThat(output.getSimilarity()).isSameAs(unsaved);
		verify(operationRepository).save(any());
	}

	@Test
	public void theRecordOffersSciPyForASimilarity() {
		assertThat(service.getAvailableAlgorithmOperations(SIMILARITY).availableNames()).containsExactly(SciPyOperation.SCIPY);
	}

	@Test
	public void aRepresentationNoOperationProducedWasCollected() {
		ClusterRepresentation produced = new PartitionsClusterRepresentation(similarity);
		ClusterRepresentation imported = new PartitionsClusterRepresentation(similarity);
		when(operationRepository.existsByOutput_Id(produced.getId())).thenReturn(true);

		assertThat(service.isCollected(produced)).isFalse();
		assertThat(service.isCollected(imported)).isTrue();
	}

	/** An algorithm operation's output starts an editing chain: walking back stops there, and there is nothing to undo. */
	@Test
	public void anAlgorithmOutputIsTheRootOfItsChain() throws Exception {
		when(clusterRepresentationRepository.findNamesBySimilarityId(SIMILARITY)).thenReturn(Collections.emptySet());
		SciPyOperation operation = cutWithoutPython();
		ClusterRepresentation output = service.runAlgorithmOperation(SIMILARITY, operation);
		when(clusterRepresentationRepository.getById(output.getId())).thenReturn(output);
		when(operationRepository.findByOutput_Id(output.getId())).thenReturn(Optional.of(operation));
		when(manualOperationRepository.findByInput_Id(output.getId())).thenReturn(Optional.empty());

		assertThat(service.rootOf(output.getId())).isSameAs(output);
		assertThat(service.currentPosition(output.getId())).isSameAs(output);
		assertThat(service.canUndoRedo(output.getId())).containsEntry("undo", false);
		assertThatThrownBy(() -> service.undo(output.getId())).hasMessage("No more operations to undo");
	}

	/** Every manual operation requires its input to be of a kind its handlers run on: there is one, and every operation offers itself for it. */
	@Test
	public void theRecordOffersEveryManualOperationForAPartitionsClusterRepresentation() {
		ClusterRepresentation input = new PartitionsClusterRepresentation(similarity);
		doReturn(input).when(service.representationRepository).getById(input.getId());

		assertThat(service.getAvailableManualOperations(input.getId()).availableNames()).containsExactlyInAnyOrder(
				FormClusterOperation.FORM_CLUSTER_OPERATION, MergeOperation.MERGE_OPERATION, RenameOperation.RENAME_OPERATION,
				SplitOperation.SPLIT_OPERATION, TransferOperation.TRANSFER_OPERATION);
	}

	/** A cluster representation the software system holds does not make its kind present: only an input does (ticket 12). */
	@Test
	public void theRecordWithholdsEveryManualOperationForAnUploadedRepresentation() {
		Representation accesses = system.getRepresentations().stream().filter(AccessesRepresentation.class::isInstance).findFirst().get();
		doReturn(accesses).when(service.representationRepository).getById(accesses.getId());

		assertThat(service.getAvailableManualOperations(accesses.getId()).availableNames()).isEmpty();
	}

	@Test
	public void aManualOperationTheInputDoesNotOfferIsRefusedBeforeItCopies() throws Exception {
		ClusterRepresentation input = mock(PartitionsClusterRepresentation.class);
		when(input.getId()).thenReturn("input");
		when(input.getSoftwareSystem()).thenReturn(system.getSoftwareSystem());
		when(clusterRepresentationRepository.getById("input")).thenReturn(input);
		// An anonymous subclass, so not ManualOperationFixture.rename. No cluster names: the refusal comes before the edit would read them.
		RenameOperation notOffered = new RenameOperation() {
			@Override
			public List<Requirement> requirements() {
				return Collections.singletonList(Requires.of(StructureRepresentation.class));
			}
		};

		assertThatThrownBy(() -> service.applyManualOperation("input", notOffered))
				.isInstanceOf(UnavailableFeatureException.class)
				.hasMessageContaining("requires a Structure representation");
		verify(input, never()).copy();
		verify(operationRepository, never()).save(any());
	}

	/** A card is the chain's current position, with its root's id as the chain's, and an edit's output gets none of its own. */
	@Test
	public void theCardsListOneEntryPerChain() throws Exception {
		ClusterRepresentation edited = new PartitionsClusterRepresentation(similarity);
		edited.setName("Edited");
		ClusterRepresentation output = new PartitionsClusterRepresentation(similarity);
		output.setName("Edited, after a rename");
		ClusterRepresentation untouched = new PartitionsClusterRepresentation(similarity);
		untouched.setName("Untouched");
		ManualOperation rename = rename("C1", "C2");
		rename.setInput(edited);
		rename.setOutput(output);
		when(operationRepository.findByOutput_Id(anyString())).thenReturn(Optional.empty());
		when(operationRepository.findByOutput_Id(output.getId())).thenReturn(Optional.of(rename));
		when(manualOperationRepository.findByInput_Id(anyString())).thenReturn(Optional.empty());
		when(manualOperationRepository.findByInput_Id(edited.getId())).thenReturn(Optional.of(rename));

		List<ClusterRepresentationDto> cards = service.chainCards(Arrays.asList(edited, output, untouched));

		assertThat(cards).extracting(ClusterRepresentationDto::getChainId).containsExactly(edited.getId(), untouched.getId());
		assertThat(cards).extracting(ClusterRepresentationDto::getId).containsExactly(output.getId(), untouched.getId());
		assertThat(cards).extracting(ClusterRepresentationDto::getName).containsExactly("Edited, after a rename", "Untouched");
	}

	/** SciPy requires only a Similarity kind; this one also requires a Structure representation, which the Accesses uploads lack. */
	private static SciPyOperation notOffered() {
		return new SciPyOperation("N", 3) {
			@Override
			public List<Requirement> requirements() {
				return Collections.singletonList(Requires.of(StructureRepresentation.class));
			}

			@Override
			public ClusterRepresentation apply(Similarity input) {
				throw new AssertionError("ran an operation the Similarity does not offer");
			}
		};
	}

	/** A SciPy operation cutting into 3 clusters, whose output is built here instead of by the Python service. */
	private static SciPyOperation cutWithoutPython() {
		return new SciPyOperation("N", 3) {
			@Override
			public ClusterRepresentation apply(Similarity input) {
				ClusterRepresentation output = new PartitionsClusterRepresentation(input);
				output.setName(input.getName() + " N3");
				return output;
			}
		};
	}
}
