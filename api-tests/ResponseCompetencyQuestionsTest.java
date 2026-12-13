package br.com.pdsars.sigevs.competency;

import br.com.pdsars.sigevs.dto.ResponseBarrierDTO;
import br.com.pdsars.sigevs.dto.ResponseCommandPostDTO;
import br.com.pdsars.sigevs.dto.ResponseSurveillanceCycleDTO;
import br.com.pdsars.sigevs.dto.ResponseVehicleDTO;
import br.com.pdsars.sigevs.dto.ResponseAreaDTO;
import br.com.pdsars.sigevs.dto.ResponseConvokedUsersDTO;
import br.com.pdsars.sigevs.dto.TeamTrackingDTO;
import br.com.pdsars.sigevs.dto.AreaPremiseDTO;
import br.com.pdsars.sigevs.dto.ResponseTeamDTO;
import br.com.pdsars.sigevs.dto.TeamMemberDTO;
import br.com.pdsars.sigevs.mappers.AreaPremiseMapper;
import br.com.pdsars.sigevs.mappers.ResponseTeamMapper;
import br.com.pdsars.sigevs.mappers.TeamMemberMapper;
import br.com.pdsars.sigevs.model.registration.Endereco;
import br.com.pdsars.sigevs.model.registration.Estabelecimento;
import br.com.pdsars.sigevs.enums.ResponseBarrierRole;
import br.com.pdsars.sigevs.enums.ResponseBarrierType;
import br.com.pdsars.sigevs.exception.UnprocessableEntityException;
import br.com.pdsars.sigevs.mappers.ResponseBarrierMapper;
import br.com.pdsars.sigevs.mappers.ResponseCommandPostMapper;
import br.com.pdsars.sigevs.mappers.ResponseConvokedUsersMapper;
import br.com.pdsars.sigevs.mappers.ResponseSurveillanceCycleMapper;
import br.com.pdsars.sigevs.mappers.ResponseVehicleMapper;
import br.com.pdsars.sigevs.mappers.ResponseAreaMapper;
import br.com.pdsars.sigevs.mappers.TeamTrackingMapper;
import br.com.pdsars.sigevs.model.*;
import br.com.pdsars.sigevs.model.registration.Usuario;
import br.com.pdsars.sigevs.repository.*;
import br.com.pdsars.sigevs.repository.registration.UsuarioRepository;
import br.com.pdsars.sigevs.service.*;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the Sanitary Response subdomain competency questions
 * (CQ-RES-01..14). One test per competency question; repositories and external services are
 * mocked (no database); mappers are the real ones wherever the answer depends
 * on what they expose.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ResponseCompetencyQuestionsTest {

    @Mock private ResponseSurveillanceCycleRepository responseSurveillanceCycleRepository;
    @Mock private ResponseAreaRepository responseAreaRepository;
    @Mock private SanitaryEventResponseRepository sanitaryEventResponseRepository;
    @Mock private ResponseTeamRepository responseTeamRepository;
    @Mock private SysEventLoggerService sysEventLoggerService;
    @Mock private ResponseSurveillanceCycleMapper responseSurveillanceCycleMapper;
    @Mock private SanitaryAnalysisRepository sanitaryAnalysisRepository;
    @Mock private SurveillanceCycleZoneRepository surveillanceCycleZoneRepository;
    @Mock private PremiseSubmissionRepository premiseSubmissionRepository;
    @Mock private AffectedAreaRepository affectedAreaRepository;

    @Mock private ResponseBarrierRepository responseBarrierRepository;
    @Mock private ResponseVehicleRepository responseVehicleRepository;
    @Mock private ResponseVehicleMapper responseVehicleMapper;
    @Mock private ResponseCommandPostRepository responseCommandPostRepository;
    @Mock private TeamTrackingRepository teamTrackingRepository;
    @Mock private TeamTrackingMapper teamTrackingMapper;
    @Mock private ResponseConvokedUsersRepository responseConvokedUsersRepository;
    @Mock private br.com.pdsars.sigevs.service.registration.UsuarioService usuarioService;

    @InjectMocks private ResponseSurveillanceCycleService cycleService;
    @InjectMocks private ResponseVehicleService vehicleService;

    private final ResponseConvokedUsersMapper convokedMapper = new ResponseConvokedUsersMapper();
    private ResponseConvokedUsersService convokedService;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        convokedService = new ResponseConvokedUsersService(
                responseConvokedUsersRepository, sanitaryEventResponseRepository,
                mock(br.com.pdsars.sigevs.repository.registration.UsuarioRepository.class),
                convokedMapper, mock(ResponseRolesRepository.class),
                responseTeamRepository, mock(TeamMemberRepository.class));
    }

    @Test
    @DisplayName("CQ-RES-01 — Quantos/quais ciclos de vigilância foram executados em uma resposta?")
    void cqRes01() {
        UUID uuid = UUID.randomUUID();
        ResponseSurveillanceCycle c1 = new ResponseSurveillanceCycle();
        c1.setCycleNumber(1);
        ResponseSurveillanceCycle c2 = new ResponseSurveillanceCycle();
        c2.setCycleNumber(2);
        when(responseSurveillanceCycleRepository.findAllBySanitaryEventResponseUuidOrderByCycleNumberAsc(uuid))
                .thenReturn(List.of(c1, c2));
        when(responseSurveillanceCycleMapper.toDto(any())).thenAnswer(inv -> {
            ResponseSurveillanceCycle cycle = inv.getArgument(0);
            ResponseSurveillanceCycleDTO dto = new ResponseSurveillanceCycleDTO();
            dto.setCycleNumber(cycle.getCycleNumber());
            return dto;
        });

        List<ResponseSurveillanceCycleDTO> cycles = cycleService.findAllByFocusResponseUuid(uuid);

        assertEquals(2, cycles.size());
        assertEquals(1, cycles.get(0).getCycleNumber());
        assertEquals(2, cycles.get(1).getCycleNumber());
    }

    // ---- real mappers: the assertions check what the service actually exposes ----

    private final TeamMemberMapper teamMemberMapper = new TeamMemberMapper();
    private final ResponseBarrierMapper realBarrierMapper = new ResponseBarrierMapper();
    private final ResponseAreaMapper realAreaMapper = new ResponseAreaMapper(new AreaPremiseMapper());

    private ResponseTeamService teamService() {
        return new ResponseTeamService(responseTeamRepository, sanitaryEventResponseRepository,
                mock(TeamTypeRepository.class), mock(ResponseRolesRepository.class),
                mock(UsuarioRepository.class), new ResponseTeamMapper(teamMemberMapper), teamMemberMapper,
                sysEventLoggerService, responseAreaRepository, responseBarrierRepository,
                responseVehicleRepository, responseSurveillanceCycleRepository);
    }

    private ResponseBarrierService realBarrierService() {
        return new ResponseBarrierService(responseBarrierRepository, responseTeamRepository,
                responseSurveillanceCycleRepository, realBarrierMapper, sysEventLoggerService);
    }

    private ResponseAreaService realAreaService() {
        return new ResponseAreaService(responseAreaRepository, responseTeamRepository,
                mock(br.com.pdsars.sigevs.repository.registration.EstabelecimentoRepository.class),
                realAreaMapper, sysEventLoggerService, premiseSubmissionRepository,
                surveillanceCycleZoneRepository);
    }

    private static ResponseSurveillanceCycle cycle(int number) {
        ResponseSurveillanceCycle cycle = new ResponseSurveillanceCycle();
        cycle.setCycleNumber(number);
        return cycle;
    }

    private static ResponseTeam team(String name, ResponseSurveillanceCycle cycle) {
        TeamType type = new TeamType();
        type.setTypeName("VIGILANCIA");
        ResponseTeam team = new ResponseTeam();
        team.setTeamName(name);
        team.setIsActive(true);
        team.setTeamType(type);
        team.setResponseSurveillanceCycle(cycle);
        return team;
    }

    private static ResponseBarrier barrier(String name, ResponseSurveillanceCycle cycle) {
        ResponseBarrier barrier = new ResponseBarrier();
        barrier.setBarrierName(name);
        barrier.setType(ResponseBarrierType.FIXED);
        barrier.setRole(ResponseBarrierRole.SANITARY);
        barrier.setSurveillanceCycle(cycle);
        return barrier;
    }

    private static AreaPremise areaPremise(String code, boolean completed) {
        Estabelecimento premise = new Estabelecimento();
        premise.setCodigoEstabelecimento(code);
        premise.setNomeEstabelecimento("Granja " + code);
        premise.setEndereco(new Endereco());
        AreaPremise areaPremise = new AreaPremise();
        areaPremise.setPremise(premise);
        areaPremise.setIsCompleted(completed);
        return areaPremise;
    }

    @Test
    @DisplayName("CQ-RES-02 — Quais equipes estão alocadas em cada ciclo de vigilância?")
    void cqRes02() {
        UUID uuid = UUID.randomUUID();
        when(responseTeamRepository.findAllByFocusResponseUuid(uuid)).thenReturn(List.of(
                team("Equipe A", cycle(1)), team("Equipe B", cycle(1)), team("Equipe A", cycle(2))));

        List<ResponseTeamDTO> teams = teamService().findByFocusResponseUuid(uuid);

        assertEquals(List.of(1, 1, 2), teams.stream().map(ResponseTeamDTO::getCycleNumber).toList(),
                "each team is reported with the cycle it is allocated to");
        assertEquals("EQUIPE A - CICLO 2", teams.get(2).getTeamNameCycle(),
                "the same team name in another cycle is a different allocation");
    }

    @Test
    @DisplayName("CQ-RES-03 — Quais profissionais compõem cada equipe e qual sua função?")
    void cqRes03() {
        UUID uuid = UUID.randomUUID();
        ResponseTeam team = team("Equipe A", cycle(1));
        team.addTeamMember(member(1, "Joao Silva", "COORDENADOR"));
        team.addTeamMember(member(2, "Ana Lima", "VETERINARIO"));
        when(responseTeamRepository.findAllByFocusResponseUuid(uuid)).thenReturn(List.of(team));

        List<TeamMemberDTO> members = teamService().findByFocusResponseUuid(uuid).get(0).getTeamMembers();

        assertEquals(List.of("Joao Silva", "Ana Lima"), members.stream().map(TeamMemberDTO::getUserName).toList());
        assertEquals(List.of("COORDENADOR", "VETERINARIO"), members.stream().map(TeamMemberDTO::getRoleName).toList(),
                "each member carries the role played in the team");
    }

    private static TeamMember member(int userId, String name, String role) {
        Usuario user = new Usuario();
        user.setIdUsuario(userId);
        user.setNome(name);
        ResponseRoles responseRole = new ResponseRoles();
        responseRole.setRoleName(role);
        TeamMember member = new TeamMember();
        member.setUser(user);
        member.setRole(responseRole);
        member.setIsActive(true);
        return member;
    }

    @Test
    @DisplayName("CQ-RES-04 — Uma barreira sanitária pode estar ativa em vários ciclos ao mesmo tempo?")
    void cqRes04() {
        // structural: a barrier record has a single cycle reference
        long cycleFields = java.util.Arrays.stream(ResponseBarrier.class.getDeclaredFields())
                .map(Field::getType)
                .filter(type -> type == ResponseSurveillanceCycle.class)
                .count();
        assertEquals(1, cycleFields, "ResponseBarrier references exactly one cycle");

        // behavioural: the per-cycle query returns that cycle's barriers only
        when(responseBarrierRepository.findBySurveillanceCycleId(20L))
                .thenReturn(List.of(barrier("Barreira BR-287", cycle(2)), barrier("Barreira RS-124", cycle(2))));

        List<ResponseBarrierDTO> barriers = realBarrierService().findBySurveillanceCycleId(20L);

        assertEquals(List.of("Barreira BR-287", "Barreira RS-124"),
                barriers.stream().map(ResponseBarrierDTO::getBarrierName).toList());
        assertTrue(barriers.stream().allMatch(b -> b.getCycleNumber() == 2));
    }

    @Test
    @DisplayName("CQ-RES-05 — Uma nova ZonaPorCiclo é criada por ciclo (replicação não reusa dados)")
    void cqRes05() {
        UUID uuid = UUID.randomUUID();
        var options = new br.com.pdsars.sigevs.dto.CycleReplicationOptionsDTO(true, false, false, false);

        // replication targets cycles after cycle 1
        assertThrows(br.com.pdsars.sigevs.exception.BadRequestException.class,
                () -> cycleService.replicateData(uuid, 1, options));

        when(responseSurveillanceCycleRepository.findBySanitaryEventResponseUuidAndCycleNumber(uuid, 2))
                .thenReturn(Optional.of(new ResponseSurveillanceCycle()));
        when(responseTeamRepository.existsByResponseSurveillanceCycleId(any())).thenReturn(true);

        // a cycle that already has data is not repopulated: zones/teams are per cycle
        assertThrows(UnprocessableEntityException.class,
                () -> cycleService.replicateData(uuid, 2, options));
    }

    @Test
    @DisplayName("CQ-RES-06 — Qual o histórico de rastreamento GPS das equipes?")
    void cqRes06() {
        when(teamTrackingRepository.findByTeamId(1L)).thenReturn(List.of(new TeamTracking(), new TeamTracking()));
        when(teamTrackingMapper.toDTO(any(TeamTracking.class))).thenReturn(new TeamTrackingDTO());

        TeamTrackingService trackingService = new TeamTrackingService(teamTrackingRepository, teamTrackingMapper);
        List<TeamTrackingDTO> trackings = trackingService.findByTeamId(1L);

        assertEquals(2, trackings.size());
    }

    @Test
    @DisplayName("CQ-RES-07 — Uma equipe pertence a um único ciclo por vez (estrutural)")
    void cqRes07() {
        long cycleFields = java.util.Arrays.stream(ResponseTeam.class.getDeclaredFields())
                .map(Field::getType)
                .filter(type -> type == ResponseSurveillanceCycle.class)
                .count();
        assertEquals(1, cycleFields,
                "ResponseTeam has a single cycle FK: a team is allocated to one cycle at a time");
    }

    @Test
    @DisplayName("CQ-RES-08 — Quais áreas operacionais foram atribuídas a cada equipe?")
    void cqRes08() {
        ResponseArea north = new ResponseArea();
        north.setAreaName("Setor Norte");
        ResponseArea south = new ResponseArea();
        south.setAreaName("Setor Sul");
        when(responseAreaRepository.findByTeamId(1L)).thenReturn(List.of(north, south));

        List<ResponseAreaDTO> areas = realAreaService().findByTeamId(1L);

        assertEquals(List.of("Setor Norte", "Setor Sul"), areas.stream().map(ResponseAreaDTO::getAreaName).toList());
        verify(responseAreaRepository).findByTeamId(1L);
    }

    @Test
    @DisplayName("CQ-RES-09 — Quais barreiras sanitárias estão ativas em uma resposta?")
    void cqRes09() {
        UUID uuid = UUID.randomUUID();
        when(responseBarrierRepository.findByFocusResponseUuid(uuid))
                .thenReturn(List.of(barrier("Barreira BR-287", cycle(1)), barrier("Barreira RS-124", cycle(2))));

        List<ResponseBarrierDTO> barriers = realBarrierService().findByFocusResponseUuid(uuid);

        assertEquals(List.of("Barreira BR-287", "Barreira RS-124"),
                barriers.stream().map(ResponseBarrierDTO::getBarrierName).toList());
        assertEquals(List.of(1, 2), barriers.stream().map(ResponseBarrierDTO::getCycleNumber).toList(),
                "the response-level view keeps each barrier's cycle");
    }

    @Test
    @DisplayName("CQ-RES-10 — Quais propriedades estão atribuídas a cada área operacional?")
    void cqRes10() {
        ResponseArea area = new ResponseArea();
        area.setAreaName("Setor Norte");
        area.addPremise(areaPremise("SDA-001", false));
        area.addPremise(areaPremise("SDA-002", false));
        when(responseAreaRepository.findByTeamId(1L)).thenReturn(List.of(area));

        List<AreaPremiseDTO> premises = realAreaService().findByTeamId(1L).get(0).getPremises();

        assertEquals(List.of("SDA-001", "SDA-002"), premises.stream().map(AreaPremiseDTO::getPremiseCode).toList());
    }

    @Test
    @DisplayName("CQ-RES-11 — Qual o tipo (fixo/móvel) e função (sanitária/desvio) da barreira?")
    void cqRes11() {
        ResponseBarrier barrier = new ResponseBarrier();
        barrier.setType(ResponseBarrierType.FIXED);
        barrier.setRole(ResponseBarrierRole.SANITARY);

        assertEquals(ResponseBarrierType.FIXED, barrier.getType());
        assertEquals("Posto Fixo", barrier.getType().getLabel());
        assertEquals(ResponseBarrierRole.SANITARY, barrier.getRole());
        assertEquals("Barreira Sanitária", barrier.getRole().getLabel());
    }

    @Test
    @DisplayName("CQ-RES-12 — Quais veículos estão alocados a cada equipe?")
    void cqRes12() {
        when(responseVehicleRepository.findByTeamId(1L)).thenReturn(List.of(new ResponseVehicle()));
        when(responseVehicleMapper.toDTO(any(ResponseVehicle.class))).thenReturn(new ResponseVehicleDTO());

        List<ResponseVehicleDTO> vehicles = vehicleService.findByTeamId(1L);

        assertEquals(1, vehicles.size());
    }

    @Test
    @DisplayName("CQ-RES-13 — Onde está localizado o posto de comando da resposta?")
    void cqRes13() {
        UUID uuid = UUID.randomUUID();
        ResponseCommandPost entity = new ResponseCommandPost();
        entity.setName("Posto de Comando Montenegro");
        entity.setAddress("Inspetoria Veterinaria de Montenegro");
        entity.setLatitude(new java.math.BigDecimal("-29.6886"));
        entity.setLongitude(new java.math.BigDecimal("-51.4611"));
        when(responseCommandPostRepository.findBySanitaryEventResponseUuid(uuid)).thenReturn(Optional.of(entity));

        ResponseCommandPostService service = new ResponseCommandPostService(responseCommandPostRepository,
                sanitaryEventResponseRepository, new ResponseCommandPostMapper(), sysEventLoggerService);
        ResponseCommandPostDTO post = service.findByFocusResponseUuid(uuid);

        assertEquals("Posto de Comando Montenegro", post.getName());
        assertEquals(new java.math.BigDecimal("-29.6886"), post.getLatitude());
        assertEquals(new java.math.BigDecimal("-51.4611"), post.getLongitude());
    }

    @Test
    @DisplayName("CQ-RES-14 — Quais profissionais foram convocados e qual seu status de quarentena?")
    void cqRes14() {
        UUID uuid = UUID.randomUUID();
        SanitaryEventResponse response = new SanitaryEventResponse();
        when(sanitaryEventResponseRepository.findByUuid(uuid)).thenReturn(Optional.of(response));

        ResponseConvokedUsers summoned = ResponseConvokedUsers.builder().build();
        summoned.setIsDirty(false);
        summoned.setIsActive(true);
        summoned.setIsManagement(true);
        summoned.setIsObserver(false);
        Usuario user = new Usuario();
        user.setIdUsuario(7);
        user.setNome("Joao Silva");
        summoned.setUser(user);
        when(responseConvokedUsersRepository.findBySanitaryEventResponse(response))
                .thenReturn(List.of(summoned));

        List<ResponseConvokedUsersDTO> result = convokedService.findByFocusResponseUuid(uuid);

        assertEquals(1, result.size());
        assertFalse(result.get(0).getIsDirty(), "quarantine status exposed (dirty=false)");
        assertTrue(result.get(0).getIsManagement());
        assertEquals("Joao Silva", result.get(0).getUserName());
    }
}
