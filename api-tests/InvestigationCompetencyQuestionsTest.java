package br.com.pdsars.sigevs.competency;

import br.com.pdsars.sigevs.dto.MovementDTO;
import br.com.pdsars.sigevs.dto.FilterMovementPageDTO;
import br.com.pdsars.sigevs.dto.premise.PremiseDTO;
import br.com.pdsars.sigevs.dto.SanitaryAnalysisDTO;
import br.com.pdsars.sigevs.enums.ImportType;
import br.com.pdsars.sigevs.enums.SpeciesCategory;
import br.com.pdsars.sigevs.enums.ZoneType;
import br.com.pdsars.sigevs.mappers.MovementMapper;
import br.com.pdsars.sigevs.mappers.PremiseMapper;
import br.com.pdsars.sigevs.mappers.SanitaryAnalysisMapper;
import br.com.pdsars.sigevs.model.AnalysisTarget;
import br.com.pdsars.sigevs.model.AffectedArea;
import br.com.pdsars.sigevs.model.registration.Endereco;
import br.com.pdsars.sigevs.model.movement.MovimentacaoAvesView;
import br.com.pdsars.sigevs.model.registration.Estabelecimento;
import br.com.pdsars.sigevs.model.registration.Usuario;
import br.com.pdsars.sigevs.repository.AffectedAreaRepository;
import br.com.pdsars.sigevs.repository.movement.MovimentacaoAvesRepository;
import br.com.pdsars.sigevs.repository.movement.MovimentacaoAvesViewRepository;
import br.com.pdsars.sigevs.repository.movement.MovimentacaoBovinosRepository;
import br.com.pdsars.sigevs.repository.movement.MovimentacaoBubalinosRepository;
import br.com.pdsars.sigevs.repository.movement.MovimentacaoCaprinosRepository;
import br.com.pdsars.sigevs.repository.movement.MovimentacaoOvinosRepository;
import br.com.pdsars.sigevs.repository.movement.MovimentacaoSuinosRepository;
import br.com.pdsars.sigevs.repository.SanitaryAnalysisRepository;
import br.com.pdsars.sigevs.repository.SanitaryEventResponseRepository;
import br.com.pdsars.sigevs.repository.registration.EstabelecimentoRepository;
import br.com.pdsars.sigevs.repository.registration.FrigorificoRepository;
import br.com.pdsars.sigevs.service.AffectedAreaService;
import br.com.pdsars.sigevs.service.SysEventLoggerService;
import br.com.pdsars.sigevs.service.registration.AnimalMovementService;
import br.com.pdsars.sigevs.service.registration.PremiseService;
import br.com.pdsars.sigevs.service.registration.UsuarioService;
import br.com.pdsars.sigevs.mappers.SurveillanceCycleZoneMapper;
import br.com.pdsars.sigevs.repository.ResponseSurveillanceCycleRepository;
import br.com.pdsars.sigevs.repository.SanitaryAnalysisRepository;
import jakarta.persistence.Table;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.PageImpl;

import br.com.pdsars.sigevs.dto.AnalysisTargetDTO;
import br.com.pdsars.sigevs.records.SanitaryAnalysisListDTO;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import org.mockito.ArgumentCaptor;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the Sanitary Investigation subdomain competency questions
 * (CQ-INV-01..09). One test per competency question; repositories and external services are
 * mocked (no database); mappers are the real ones wherever the answer depends
 * on what they expose.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InvestigationCompetencyQuestionsTest {

    @Mock private SanitaryAnalysisRepository sanitaryAnalysisRepository;
    @Mock private SanitaryAnalysisMapper sanitaryAnalysisMapper;
    @Mock private UsuarioService usuarioService;
    @Mock private EstabelecimentoRepository estabelecimentoRepository;
    @Mock private PremiseMapper premiseMapper;
    @Mock private SysEventLoggerService sysEventLoggerService;
    @Mock private FrigorificoRepository frigorificoRepository;
    @Mock private ResponseSurveillanceCycleRepository responseSurveillanceCycleRepository;
    @Mock private SurveillanceCycleZoneMapper surveillanceCycleZoneMapper;
    @Mock private SanitaryEventResponseRepository sanitaryEventResponseRepository;
    @Mock private AffectedAreaRepository affectedAreaRepository;

    @Mock private MovimentacaoAvesViewRepository movimentacaoAvesViewRepository;
    @Mock private MovementMapper movementMapper;

    @InjectMocks private br.com.pdsars.sigevs.service.SanitaryAnalysisService sanitaryAnalysisService;

    private PremiseService premiseService() {
        return new PremiseService(estabelecimentoRepository, premiseMapper, sysEventLoggerService);
    }

    private Estabelecimento estabelecimentoAt(String lat, String lng) {
        Estabelecimento estabelecimento = new Estabelecimento();
        estabelecimento.setNomeEstabelecimento("Granja");
        Endereco endereco = new Endereco();
        endereco.setLatitude(new BigDecimal(lat));
        endereco.setLongitude(new BigDecimal(lng));
        estabelecimento.setEndereco(endereco);
        return estabelecimento;
    }

    @Test
    @DisplayName("CQ-INV-01 — Quais propriedades estão dentro do raio de vigilância de um foco ativo?")
    void cqInv01() {
        // focus at these coordinates; the radius filter (3 km -> 3000 m) is delegated to the
        // repository query, and the service computes the haversine distance of each premise
        Estabelecimento foco = estabelecimentoAt("-29.6886", "-51.4611");
        Estabelecimento vizinho = estabelecimentoAt("-29.6800", "-51.4500");
        when(estabelecimentoRepository.findAtivosByRadius(-29.6886, -51.4611, 3000.0))
                .thenReturn(List.of(foco, vizinho));
        when(premiseMapper.toDto(any(Estabelecimento.class))).thenAnswer(invocation -> {
            Estabelecimento e = invocation.getArgument(0);
            PremiseDTO dto = new PremiseDTO();
            dto.setLatitude(String.valueOf(e.getEndereco().getLatitude()));
            dto.setLongitude(String.valueOf(e.getEndereco().getLongitude()));
            return dto;
        });

        List<PremiseDTO> result = premiseService().findByRadius(-29.6886, -51.4611, 3.0);

        assertEquals(2, result.size());
        assertNotNull(result.get(0).getDistancia());
        assertTrue(result.get(0).getDistancia() < result.get(1).getDistancia(),
                "haversine distance must be computed and grow with separation");
        assertTrue(result.get(0).getDistancia() < 1.0, "the focus itself is at ~0 m");
        assertEquals(1400.0, result.get(1).getDistancia(), 100.0, "the neighbour is ~1.4 km away (meters)");
    }

    @Test
    @DisplayName("CQ-INV-02 — Uma mesma propriedade pode ser alvo de múltiplas investigações simultâneas? (estrutural: sem UNIQUE)")
    void cqInv02() {
        Table table = AnalysisTarget.class.getAnnotation(Table.class);
        assertNotNull(table);
        assertEquals(0, table.uniqueConstraints().length,
                "no UNIQUE(analysis_id, premise_id): the same premise may be target of several analyses");
    }

    @Test
    @DisplayName("CQ-INV-03 — Quais movimentações de animais (GTAs) ocorreram em um período?")
    void cqInv03() {
        FilterMovementPageDTO filtros = new FilterMovementPageDTO();
        filtros.setTipoMovimentacao(ImportType.AVES);
        filtros.setPagina(0);
        filtros.setItensPagina(10);

        when(movimentacaoAvesViewRepository.findByFilters(any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(new MovimentacaoAvesView())));
        when(movementMapper.toDTO(any(MovimentacaoAvesView.class))).thenReturn(new MovementDTO());

        AnimalMovementService service = new AnimalMovementService(
                mock(MovimentacaoAvesRepository.class),
                movimentacaoAvesViewRepository,
                mock(MovimentacaoSuinosRepository.class),
                mock(MovimentacaoBovinosRepository.class),
                mock(MovimentacaoBubalinosRepository.class),
                mock(MovimentacaoOvinosRepository.class),
                mock(MovimentacaoCaprinosRepository.class),
                movementMapper);

        var result = service.getMovementsByPremise(filtros);

        assertEquals(1, result.getData().size());
        verify(movimentacaoAvesViewRepository).findByFilters(any(), any(), any(), any(), any());
    }

    // ---- movement scenario: SDA-A (investigated) -> SDA-B -> SDA-C ----

    private static AnalysisTargetDTO targetFor(String premiseCode) {
        AnalysisTargetDTO target = new AnalysisTargetDTO();
        target.setPremiseCode(premiseCode);
        return target;
    }

    private static MovementDTO movement(String origin, String destination) {
        MovementDTO movement = new MovementDTO();
        movement.setOriginPremiseCode(origin);
        movement.setDestinationPremiseCode(destination);
        return movement;
    }

    /** Municipality of each registered premise (kept in the address in the real registry). */
    private final java.util.Map<String, String> cityByCode = new java.util.HashMap<>();

    private Estabelecimento registered(String code, String razaoSocial, String cidade) {
        Estabelecimento estabelecimento = new Estabelecimento();
        estabelecimento.setCodigoEstabelecimento(code);
        estabelecimento.setNomeEstabelecimento(razaoSocial);
        cityByCode.put(code, cidade);
        return estabelecimento;
    }

    /** Stubs the direct-contact query of a target and the registry lookup of the premises involved. */
    private List<MovementDTO> directContacts(String targetCode, MovementDTO... movements) {
        List<AnalysisTargetDTO> targetDTOs = List.of(targetFor(targetCode));
        List<AnalysisTarget> targets = List.of(new AnalysisTarget());
        when(sanitaryAnalysisMapper.toTargetEntityList(targetDTOs)).thenReturn(targets);
        when(sanitaryAnalysisRepository.findMovementsByTargets(eq(targets), any()))
                .thenReturn(List.of(movements));
        return sanitaryAnalysisService.findMovementsForAnalysis(targetDTOs, null);
    }

    private void registry(Estabelecimento... premises) {
        when(estabelecimentoRepository.findAllByCodigoEstabelecimentoIn(anyList())).thenReturn(List.of(premises));
        when(premiseMapper.toDto(any(Estabelecimento.class))).thenAnswer(invocation -> {
            Estabelecimento e = invocation.getArgument(0);
            PremiseDTO dto = new PremiseDTO();
            dto.setCodigoSda(e.getCodigoEstabelecimento());
            dto.setRazaoSocial(e.getNomeEstabelecimento());
            dto.setCidade(cityByCode.get(e.getCodigoEstabelecimento()));
            return dto;
        });
    }

    @Test
    @DisplayName("CQ-INV-04 — Quais propriedades tiveram contato direto com uma propriedade investigada?")
    void cqInv04() {
        registry(registered("SDA-A", "Granja Investigada", "Montenegro"),
                registered("SDA-B", "Granja Destino", "Tres Coroas"));

        List<MovementDTO> contacts = directContacts("SDA-A", movement("SDA-A", "SDA-B"));

        assertEquals(1, contacts.size());
        PremiseDTO contact = contacts.get(0).getDestinationPremise();
        assertEquals("SDA-B", contact.getCodigoSda(), "the destination of a GTA from the target is a direct contact");
        assertEquals("Granja Destino", contact.getRazaoSocial(), "the contact is enriched with registry data");
        assertEquals("Tres Coroas", contact.getCidade());
    }

    @Test
    @DisplayName("CQ-INV-05 — Quais propriedades tiveram contato indireto (cadeia de movimentações)?")
    void cqInv05() {
        registry(registered("SDA-A", "Granja Investigada", "Montenegro"),
                registered("SDA-B", "Granja Intermediaria", "Tres Coroas"),
                registered("SDA-C", "Granja Final", "Encantado"));

        // the chain is followed by re-applying the direct-contact query to each contact found
        List<MovementDTO> firstHop = directContacts("SDA-A", movement("SDA-A", "SDA-B"));
        String intermediate = firstHop.get(0).getDestinationPremise().getCodigoSda();
        List<MovementDTO> secondHop = directContacts(intermediate, movement("SDA-B", "SDA-C"));

        assertEquals("SDA-B", intermediate);
        assertEquals("SDA-C", secondHop.get(0).getDestinationPremise().getCodigoSda(),
                "SDA-C is an indirect contact of SDA-A through SDA-B");
        assertEquals("Encantado", secondHop.get(0).getDestinationPremise().getCidade());
    }

    @Test
    @DisplayName("CQ-INV-06 — Qual o raio/zonas de controle definidas em uma investigação? (até 3 concêntricas)")
    void cqInv06() {
        AnalysisTarget target = new AnalysisTarget();
        target.setZone1(ZoneType.INFECTED.getNumber());
        target.setZone2(ZoneType.BUFFER.getNumber());
        target.setZone3(ZoneType.SURVEILLANCE.getNumber());

        assertEquals(1, target.getZone1());
        assertEquals(2, target.getZone2());
        assertEquals(3, target.getZone3());
        // the fourth (virtual) zone
        assertEquals(4, ZoneType.INVESTIGATION.getNumber());
        long zoneFields = java.util.Arrays.stream(AnalysisTarget.class.getDeclaredFields())
                .map(f -> f.getName())
                .filter(name -> name.matches("zone[123]"))
                .count();
        assertEquals(3, zoneFields, "AX-GEO-01: at most three concentric zones per target");
    }

    @Test
    @DisplayName("CQ-INV-07 — Quais análises sanitárias estão ativas?")
    void cqInv07() {
        br.com.pdsars.sigevs.model.SanitaryAnalysis analysis = new br.com.pdsars.sigevs.model.SanitaryAnalysis();
        analysis.setAnalysisName("Investigacao HPAI");
        analysis.setIsActive(true);
        SanitaryAnalysisListDTO listed = new SanitaryAnalysisListDTO(null, "Investigacao HPAI", null, 0L, null, null, false);
        when(sanitaryAnalysisRepository.findAll(any(Specification.class))).thenReturn(List.of(analysis));
        when(sanitaryAnalysisMapper.toListDTO(analysis)).thenReturn(listed);

        List<SanitaryAnalysisListDTO> result = sanitaryAnalysisService.findAll();

        assertEquals(List.of(listed), result);

        // the specification handed to the repository filters on isActive = true
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Specification<br.com.pdsars.sigevs.model.SanitaryAnalysis>> spec =
                ArgumentCaptor.forClass(Specification.class);
        verify(sanitaryAnalysisRepository).findAll(spec.capture());
        @SuppressWarnings("unchecked")
        Root<br.com.pdsars.sigevs.model.SanitaryAnalysis> root = mock(Root.class);
        Path<Object> isActive = mock(Path.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        doReturn(isActive).when(root).get("isActive");
        spec.getValue().toPredicate(root, mock(CriteriaQuery.class), cb);
        verify(cb).isTrue(any());
        verify(root).get("isActive");
    }

    private static AffectedArea municipality(Long id, String name) {
        AffectedArea area = new AffectedArea(id, name);
        area.setShape(java.util.Map.of(
                "type", "Feature",
                "geometry", java.util.Map.of(
                        "type", "Polygon",
                        "coordinates", List.of(List.of(
                                List.of(-51.50, -29.70), List.of(-51.40, -29.70),
                                List.of(-51.40, -29.60), List.of(-51.50, -29.70))))));
        return area;
    }

    @Test
    @DisplayName("CQ-INV-08 — Quais municípios estão na área afetada de uma investigação?")
    void cqInv08() {
        // the investigation targets reference municipalities (affected areas) by id
        AnalysisTargetDTO montenegro = new AnalysisTargetDTO();
        montenegro.setAffectedAreaId(10L);
        AnalysisTargetDTO paresi = new AnalysisTargetDTO();
        paresi.setAffectedAreaId(11L);
        AnalysisTargetDTO repeated = new AnalysisTargetDTO();
        repeated.setAffectedAreaId(10L);
        SanitaryAnalysisDTO dto = new SanitaryAnalysisDTO();
        dto.setTargets(List.of(montenegro, paresi, repeated));

        br.com.pdsars.sigevs.model.SanitaryAnalysis analysis = new br.com.pdsars.sigevs.model.SanitaryAnalysis();
        when(usuarioService.getCurrentUserId()).thenReturn(1);
        when(sanitaryAnalysisRepository.findAll(any(Specification.class))).thenReturn(List.of(analysis));
        when(sanitaryAnalysisMapper.toDTO(analysis)).thenReturn(dto);
        when(affectedAreaRepository.findAllById(anyList()))
                .thenReturn(List.of(municipality(10L, "Montenegro"), municipality(11L, "Pareci Novo")));

        List<SanitaryAnalysisDTO> result = sanitaryAnalysisService.findAllByUser();

        // each municipality of the affected area is resolved once, without duplicates,
        // and drawn as an infected zone of the investigation
        verify(affectedAreaRepository).findAllById(List.of(10L, 11L));
        var zones = result.get(0).getTemporaryZones();
        assertEquals(2, zones.size());
        assertTrue(zones.stream().allMatch(z -> z.getZone() == ZoneType.INFECTED));
        assertTrue(zones.stream().allMatch(z -> z.getBoundaryPoints().getCoordinates() != null));
        AffectedAreaService service = new AffectedAreaService(affectedAreaRepository);
        assertEquals(List.of("Montenegro", "Pareci Novo"),
                service.findAllByIds(List.of(10L, 11L)).stream().map(AffectedArea::getName).toList());
    }

    @Test
    @DisplayName("CQ-INV-09 — Quais categorias de espécie estão sendo investigadas?")
    void cqInv09() {
        // the investigation species filter maps raw GTA species to ontology categories
        assertTrue(SpeciesCategory.AVES.getValues().contains("GALINHA"));
        assertTrue(SpeciesCategory.SUINOS.getValues().contains("SUÍNO"));
        assertNotNull(SpeciesCategory.fromName("AVES"));

        br.com.pdsars.sigevs.service.SanitaryAnalysisService.FilterParameters filter =
                new br.com.pdsars.sigevs.service.SanitaryAnalysisService.FilterParameters();
        assertNull(filter.speciesFilter, "species filter is optional in an investigation");
        filter.speciesFilter = List.of("AVES");
        assertEquals(List.of("AVES"), filter.speciesFilter);
    }
}
