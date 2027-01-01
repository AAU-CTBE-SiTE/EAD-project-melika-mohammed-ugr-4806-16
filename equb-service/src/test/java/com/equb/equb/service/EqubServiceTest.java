package com.equb.equb.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.equb.equb.config.EqubProperties;
import com.equb.equb.dto.CreateEqubRequest;
import com.equb.equb.dto.CurrentRoundResponse;
import com.equb.equb.dto.EqubDetailResponse;
import com.equb.equb.dto.EqubResponse;
import com.equb.equb.dto.MemberResponse;
import com.equb.equb.dto.MyEqubResponse;
import com.equb.equb.dto.PageResponse;
import com.equb.equb.dto.RoundResponse;
import com.equb.equb.entity.Equb;
import com.equb.equb.entity.EqubStatus;
import com.equb.equb.entity.Membership;
import com.equb.equb.entity.Round;
import com.equb.equb.entity.RoundStatus;
import com.equb.equb.exception.AlreadyMemberException;
import com.equb.equb.exception.EqubFullException;
import com.equb.equb.exception.EqubNotFoundException;
import com.equb.equb.exception.MemberLimitTooHighException;
import com.equb.equb.exception.NotEnoughMembersException;
import com.equb.equb.exception.WrongEqubStateException;
import com.equb.equb.repository.EqubCount;
import com.equb.equb.repository.EqubRepository;
import com.equb.equb.repository.MembershipRepository;
import com.equb.equb.repository.RoundRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class EqubServiceTest {

    private static final Long EQUB_ID = 5L;

    private static final LocalDate TODAY = LocalDate.of(2027, 1, 10);

    // The clock always says this moment. It is still 9 January in UTC, but already 10 January in Addis Ababa.
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2027-01-09T22:00:00Z"), ZoneId.of("Africa/Addis_Ababa"));

    // Page 1 is the second page, because pages start at 0. The newest equb has the highest id.
    private static final PageRequest SECOND_PAGE = PageRequest.of(1, 2, Sort.by("id").descending());

    @Mock
    private EqubRepository equbRepository;

    @Mock
    private MembershipRepository membershipRepository;

    @Mock
    private RoundRepository roundRepository;

    private final EqubProperties properties = new EqubProperties();

    private EqubService equbService;

    @BeforeEach
    void setUp() {
        properties.setMaxMembers(12);
        // The "shuffle" of these tests turns the list around, so the result is always known.
        equbService = new EqubService(equbRepository, membershipRepository, roundRepository, properties,
                Collections::reverse, CLOCK);
    }

    private static Equb equbWith(EqubStatus status) {
        Equb equb = new Equb("Family", new BigDecimal("500.00"), 3, 30, 1L);
        ReflectionTestUtils.setField(equb, "id", EQUB_ID);
        equb.setStatus(status);
        return equb;
    }

    private static CreateEqubRequest requestWithLimit(int memberLimit) {
        return new CreateEqubRequest("Family", new BigDecimal("500.00"), memberLimit, 30);
    }

    @Test
    void createSavesADraftWithTheAdminWhoCreatedIt() {
        when(equbRepository.save(any(Equb.class))).thenAnswer(call -> call.getArgument(0));

        EqubResponse response = equbService.create(requestWithLimit(12), 1L);

        assertThat(response).isEqualTo(new EqubResponse(
                null, "Family", new BigDecimal("500.00"), 12, 30, null, EqubStatus.DRAFT, 1L, 0, 0));
    }

    @Test
    void createFailsWhenTheMemberLimitIsAboveTheSetting() {
        assertThatThrownBy(() -> equbService.create(requestWithLimit(13), 1L))
                .isInstanceOf(MemberLimitTooHighException.class)
                .hasMessageContaining("12");
        verify(equbRepository, never()).save(any());
    }

    @Test
    void createUsesTheNewSettingAfterItChanges() {
        when(equbRepository.save(any(Equb.class))).thenAnswer(call -> call.getArgument(0));
        properties.setMaxMembers(20);

        assertThat(equbService.create(requestWithLimit(20), 1L).memberLimit()).isEqualTo(20);
    }

    @Test
    void openChangesADraftToOpen() {
        Equb equb = equbWith(EqubStatus.DRAFT);
        when(equbRepository.findById(EQUB_ID)).thenReturn(Optional.of(equb));

        assertThat(equbService.open(EQUB_ID).status()).isEqualTo(EqubStatus.OPEN);
        assertThat(equb.getStatus()).isEqualTo(EqubStatus.OPEN);
    }

    @ParameterizedTest
    @EnumSource(value = EqubStatus.class, names = "DRAFT", mode = EnumSource.Mode.EXCLUDE)
    void openFailsInEveryOtherState(EqubStatus status) {
        Equb equb = equbWith(status);
        when(equbRepository.findById(EQUB_ID)).thenReturn(Optional.of(equb));

        assertThatThrownBy(() -> equbService.open(EQUB_ID))
                .isInstanceOf(WrongEqubStateException.class)
                .hasMessage("You cannot open this equb because it is " + status);
        assertThat(equb.getStatus()).isEqualTo(status);
    }

    @ParameterizedTest
    @EnumSource(value = EqubStatus.class, names = {"DRAFT", "OPEN"})
    void cancelWorksFromDraftAndOpen(EqubStatus status) {
        Equb equb = equbWith(status);
        when(equbRepository.findById(EQUB_ID)).thenReturn(Optional.of(equb));

        assertThat(equbService.cancel(EQUB_ID).status()).isEqualTo(EqubStatus.CANCELLED);
        assertThat(equb.getStatus()).isEqualTo(EqubStatus.CANCELLED);
    }

    @ParameterizedTest
    @EnumSource(value = EqubStatus.class, names = {"ACTIVE", "COMPLETED", "CANCELLED"})
    void cancelFailsInEveryOtherState(EqubStatus status) {
        Equb equb = equbWith(status);
        when(equbRepository.findById(EQUB_ID)).thenReturn(Optional.of(equb));

        assertThatThrownBy(() -> equbService.cancel(EQUB_ID)).isInstanceOf(WrongEqubStateException.class);
        assertThat(equb.getStatus()).isEqualTo(status);
    }

    @Test
    void joinSavesTheMemberWhenOnePlaceIsLeft() {
        Equb equb = equbWith(EqubStatus.OPEN);
        when(equbRepository.findByIdForUpdate(EQUB_ID)).thenReturn(Optional.of(equb));
        when(membershipRepository.countByEqubId(EQUB_ID)).thenReturn(2L);
        when(membershipRepository.save(any(Membership.class))).thenAnswer(call -> call.getArgument(0));

        MemberResponse response = equbService.join(EQUB_ID, 7L, "abebe");

        ArgumentCaptor<Membership> saved = ArgumentCaptor.forClass(Membership.class);
        verify(membershipRepository).save(saved.capture());
        assertThat(saved.getValue().getEqub()).isSameAs(equb);
        assertThat(response).isEqualTo(new MemberResponse(7L, "abebe"));
    }

    @Test
    void joinFailsWhenTheEqubIsFull() {
        when(equbRepository.findByIdForUpdate(EQUB_ID)).thenReturn(Optional.of(equbWith(EqubStatus.OPEN)));
        when(membershipRepository.countByEqubId(EQUB_ID)).thenReturn(3L);

        assertThatThrownBy(() -> equbService.join(EQUB_ID, 7L, "abebe")).isInstanceOf(EqubFullException.class);
        verify(membershipRepository, never()).save(any());
    }

    @Test
    void joinFailsTheSecondTime() {
        when(equbRepository.findByIdForUpdate(EQUB_ID)).thenReturn(Optional.of(equbWith(EqubStatus.OPEN)));
        when(membershipRepository.existsByEqubIdAndUserId(EQUB_ID, 7L)).thenReturn(true);

        assertThatThrownBy(() -> equbService.join(EQUB_ID, 7L, "abebe")).isInstanceOf(AlreadyMemberException.class);
        verify(membershipRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = EqubStatus.class, names = "OPEN", mode = EnumSource.Mode.EXCLUDE)
    void joinFailsWhenTheEqubIsNotOpen(EqubStatus status) {
        when(equbRepository.findByIdForUpdate(EQUB_ID)).thenReturn(Optional.of(equbWith(status)));

        assertThatThrownBy(() -> equbService.join(EQUB_ID, 7L, "abebe")).isInstanceOf(WrongEqubStateException.class);
        verify(membershipRepository, never()).save(any());
    }

    @Test
    void startSavesTheShuffledOrderAndCreatesRoundOne() {
        Equb equb = equbWith(EqubStatus.OPEN);
        Membership abebe = new Membership(equb, 7L, "abebe");
        Membership sara = new Membership(equb, 8L, "sara");
        Membership dawit = new Membership(equb, 9L, "dawit");
        when(equbRepository.findByIdForUpdate(EQUB_ID)).thenReturn(Optional.of(equb));
        when(membershipRepository.findByEqubIdOrderById(EQUB_ID)).thenReturn(List.of(abebe, sara, dawit));

        EqubResponse response = equbService.start(EQUB_ID);

        assertThat(response.status()).isEqualTo(EqubStatus.ACTIVE);
        assertThat(response.startDate()).isEqualTo(TODAY);
        assertThat(response.memberCount()).isEqualTo(3);
        assertThat(response.paidRounds()).isZero();
        assertThat(dawit.getPayoutOrder()).isEqualTo(1);
        assertThat(sara.getPayoutOrder()).isEqualTo(2);
        assertThat(abebe.getPayoutOrder()).isEqualTo(3);
        ArgumentCaptor<Round> saved = ArgumentCaptor.forClass(Round.class);
        verify(roundRepository).save(saved.capture());
        assertThat(saved.getValue().getEqub()).isSameAs(equb);
        assertThat(saved.getValue().getRoundNo()).isEqualTo(1);
        assertThat(saved.getValue().getRecipient()).isSameAs(dawit);
        assertThat(saved.getValue().getStatus()).isEqualTo(RoundStatus.COLLECTING);
        assertThat(saved.getValue().getDueDate()).isEqualTo(LocalDate.of(2027, 2, 9));
    }

    @Test
    void startWorksWithExactlyTwoMembers() {
        Equb equb = equbWith(EqubStatus.OPEN);
        when(equbRepository.findByIdForUpdate(EQUB_ID)).thenReturn(Optional.of(equb));
        when(membershipRepository.findByEqubIdOrderById(EQUB_ID)).thenReturn(
                List.of(new Membership(equb, 7L, "abebe"), new Membership(equb, 8L, "sara")));

        assertThat(equbService.start(EQUB_ID).status()).isEqualTo(EqubStatus.ACTIVE);
    }

    @Test
    void startFailsWithOneMember() {
        Equb equb = equbWith(EqubStatus.OPEN);
        when(equbRepository.findByIdForUpdate(EQUB_ID)).thenReturn(Optional.of(equb));
        when(membershipRepository.findByEqubIdOrderById(EQUB_ID)).thenReturn(
                List.of(new Membership(equb, 7L, "abebe")));

        assertThatThrownBy(() -> equbService.start(EQUB_ID))
                .isInstanceOf(NotEnoughMembersException.class)
                .hasMessage("An equb needs at least 2 members to start. This one has 1");
        assertThat(equb.getStatus()).isEqualTo(EqubStatus.OPEN);
        verify(roundRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = EqubStatus.class, names = "OPEN", mode = EnumSource.Mode.EXCLUDE)
    void startFailsInEveryOtherState(EqubStatus status) {
        when(equbRepository.findByIdForUpdate(EQUB_ID)).thenReturn(Optional.of(equbWith(status)));

        assertThatThrownBy(() -> equbService.start(EQUB_ID))
                .isInstanceOf(WrongEqubStateException.class)
                .hasMessage("You cannot start this equb because it is " + status);
        verify(roundRepository, never()).save(any());
    }

    @Test
    void findRoundsReturnsTheRoundsWithTheirRecipients() {
        Equb equb = equbWith(EqubStatus.ACTIVE);
        LocalDate dueDate = LocalDate.of(2027, 2, 9);
        when(equbRepository.existsById(EQUB_ID)).thenReturn(true);
        when(roundRepository.findByEqubIdWithRecipient(EQUB_ID)).thenReturn(
                List.of(new Round(equb, 1, new Membership(equb, 7L, "abebe"), dueDate)));

        assertThat(equbService.findRounds(EQUB_ID)).containsExactly(
                new RoundResponse(1, new MemberResponse(7L, "abebe"), RoundStatus.COLLECTING, dueDate, null));
    }

    @Test
    void currentRoundIsTheNewestRoundAndSaysIfTheCallerIsAMember() {
        Equb equb = equbWith(EqubStatus.ACTIVE);
        when(equbRepository.findById(EQUB_ID)).thenReturn(Optional.of(equb));
        when(roundRepository.findFirstByEqubIdOrderByRoundNoDesc(EQUB_ID)).thenReturn(Optional.of(
                new Round(equb, 2, new Membership(equb, 7L, "abebe"), LocalDate.of(2027, 3, 11))));
        when(membershipRepository.existsByEqubIdAndUserId(EQUB_ID, 7L)).thenReturn(true);

        assertThat(equbService.findCurrentRound(EQUB_ID, 7L)).isEqualTo(new CurrentRoundResponse(
                EqubStatus.ACTIVE, 2, RoundStatus.COLLECTING, new BigDecimal("500.00"), true));
        assertThat(equbService.findCurrentRound(EQUB_ID, 8L).member()).isFalse();
    }

    @Test
    void currentRoundIsEmptyBeforeTheStart() {
        when(equbRepository.findById(EQUB_ID)).thenReturn(Optional.of(equbWith(EqubStatus.OPEN)));

        assertThat(equbService.findCurrentRound(EQUB_ID, 7L)).isEqualTo(new CurrentRoundResponse(
                EqubStatus.OPEN, null, null, new BigDecimal("500.00"), false));
    }

    @Test
    void myEqubsShowMyTurnAndItsDueDate() {
        Equb started = equbWith(EqubStatus.ACTIVE);
        started.setStartDate(TODAY);
        Membership withTurn = new Membership(started, 7L, "abebe");
        withTurn.setPayoutOrder(2);
        Equb notStarted = equbWith(EqubStatus.OPEN);
        ReflectionTestUtils.setField(notStarted, "id", 6L);
        when(membershipRepository.countMembers(List.of(EQUB_ID, 6L))).thenReturn(
                List.of(new EqubCount(EQUB_ID, 3), new EqubCount(6L, 1)));
        when(roundRepository.countPaidRounds(List.of(EQUB_ID, 6L))).thenReturn(List.of(new EqubCount(EQUB_ID, 1)));
        when(membershipRepository.findByUserIdWithEqub(7L)).thenReturn(
                List.of(withTurn, new Membership(notStarted, 7L, "abebe")));

        // Turn 2 with 30 days in each round is 60 days after the start.
        assertThat(equbService.findMyEqubs(7L)).containsExactly(
                new MyEqubResponse(EqubResponse.from(started, 3, 1), 2, LocalDate.of(2027, 3, 11)),
                new MyEqubResponse(EqubResponse.from(notStarted, 1, 0), null, null));
    }

    @Test
    void everyMethodFailsWhenTheEqubDoesNotExist() {
        assertThatThrownBy(() -> equbService.findEqub(9L)).isInstanceOf(EqubNotFoundException.class);
        assertThatThrownBy(() -> equbService.open(9L)).isInstanceOf(EqubNotFoundException.class);
        assertThatThrownBy(() -> equbService.cancel(9L)).isInstanceOf(EqubNotFoundException.class);
        assertThatThrownBy(() -> equbService.join(9L, 7L, "abebe")).isInstanceOf(EqubNotFoundException.class);
        assertThatThrownBy(() -> equbService.start(9L)).isInstanceOf(EqubNotFoundException.class);
        assertThatThrownBy(() -> equbService.findRounds(9L)).isInstanceOf(EqubNotFoundException.class);
        assertThatThrownBy(() -> equbService.findCurrentRound(9L, 7L)).isInstanceOf(EqubNotFoundException.class);
    }

    @Test
    void findEqubReturnsTheEqubWithItsMembers() {
        Equb equb = equbWith(EqubStatus.OPEN);
        when(equbRepository.findById(EQUB_ID)).thenReturn(Optional.of(equb));
        when(membershipRepository.findByEqubIdOrderById(EQUB_ID)).thenReturn(
                List.of(new Membership(equb, 7L, "abebe"), new Membership(equb, 8L, "sara")));

        when(membershipRepository.countMembers(List.of(EQUB_ID))).thenReturn(List.of(new EqubCount(EQUB_ID, 2)));

        EqubDetailResponse result = equbService.findEqub(EQUB_ID);

        assertThat(result.equb()).isEqualTo(EqubResponse.from(equb, 2, 0));
        assertThat(result.members()).containsExactly(
                new MemberResponse(7L, "abebe"), new MemberResponse(8L, "sara"));
    }

    @Test
    void withoutAStatusItReturnsOnePageOfAllEqubs() {
        when(equbRepository.findAll(SECOND_PAGE)).thenReturn(
                new PageImpl<>(List.of(equbWith(EqubStatus.DRAFT)), SECOND_PAGE, 3));

        PageResponse<EqubResponse> result = equbService.findEqubs(null, 1, 2);

        assertThat(result.content()).extracting(EqubResponse::id).containsExactly(EQUB_ID);
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.totalElements()).isEqualTo(3);
        assertThat(result.totalPages()).isEqualTo(2);
    }

    @Test
    void aListCountsTheMembersAndPaidRoundsOfAllEqubsWithOneQueryEach() {
        Equb first = equbWith(EqubStatus.ACTIVE);
        Equb second = equbWith(EqubStatus.DRAFT);
        ReflectionTestUtils.setField(second, "id", 6L);
        when(equbRepository.findAll(SECOND_PAGE)).thenReturn(new PageImpl<>(List.of(first, second), SECOND_PAGE, 4));
        when(membershipRepository.countMembers(List.of(EQUB_ID, 6L))).thenReturn(List.of(new EqubCount(EQUB_ID, 3)));
        when(roundRepository.countPaidRounds(List.of(EQUB_ID, 6L))).thenReturn(List.of(new EqubCount(EQUB_ID, 2)));

        PageResponse<EqubResponse> result = equbService.findEqubs(null, 1, 2);

        // The second equb has no row in the grouped queries, so its numbers are 0.
        assertThat(result.content()).containsExactly(
                EqubResponse.from(first, 3, 2), EqubResponse.from(second, 0, 0));
        verify(membershipRepository, times(1)).countMembers(any());
        verify(roundRepository, times(1)).countPaidRounds(any());
    }

    @Test
    void withAStatusItReturnsOnlyThatStatus() {
        when(equbRepository.findByStatus(EqubStatus.OPEN, SECOND_PAGE)).thenReturn(
                new PageImpl<>(List.of(equbWith(EqubStatus.OPEN)), SECOND_PAGE, 3));

        PageResponse<EqubResponse> result = equbService.findEqubs(EqubStatus.OPEN, 1, 2);

        assertThat(result.content()).extracting(EqubResponse::status).containsExactly(EqubStatus.OPEN);
    }
}
