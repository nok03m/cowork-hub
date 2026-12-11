package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.BadRequestException;
import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.security.SecurityUtils;
import com.coworkhub.business.service.MemberService;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MemberStatus;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.entity.Role;
import com.coworkhub.persistence.entity.UserAccount;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.MembershipPlanRepository;
import com.coworkhub.persistence.repository.UserAccountRepository;
import com.coworkhub.presentation.dto.ConsumptionResponse;
import com.coworkhub.presentation.dto.MemberCreateRequest;
import com.coworkhub.presentation.dto.MemberResponse;
import com.coworkhub.presentation.dto.MemberUpdateRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.YearMonth;
import java.util.List;

@Service
public class MemberServiceImpl implements MemberService {

    private static final List<BookingStatus> CONSUMING_STATUSES = List.of(BookingStatus.PENDING,
            BookingStatus.CONFIRMED, BookingStatus.COMPLETED);

    private final MemberRepository memberRepository;
    private final MembershipPlanRepository planRepository;
    private final UserAccountRepository userAccountRepository;
    private final BookingRepository bookingRepository;
    private final PasswordEncoder passwordEncoder;

    public MemberServiceImpl(MemberRepository memberRepository, MembershipPlanRepository planRepository,
            UserAccountRepository userAccountRepository, BookingRepository bookingRepository,
            PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.planRepository = planRepository;
        this.userAccountRepository = userAccountRepository;
        this.bookingRepository = bookingRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MemberResponse> list(String name, MemberStatus status) {
        List<Member> members;
        if (StringUtils.hasText(name) && status != null) {
            members = memberRepository.findByFullNameContainingIgnoreCaseAndStatus(name, status);
        } else if (StringUtils.hasText(name)) {
            members = memberRepository.findByFullNameContainingIgnoreCase(name);
        } else if (status != null) {
            members = memberRepository.findByStatus(status);
        } else {
            members = memberRepository.findAll();
        }
        return members.stream().map(MemberResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MemberResponse getById(Long id) {
        SecurityUtils.requireOwnMemberData(id);
        return MemberResponse.from(findOrThrow(id));
    }

    @Override
    @Transactional
    public MemberResponse create(MemberCreateRequest request) {
        MembershipPlan plan = findPlanOrThrow(request.planId());
        if (memberRepository.existsByDocumentNumber(request.documentNumber())) {
            throw new BusinessRuleException("RN-11", "Document number already exists: " + request.documentNumber());
        }
        if (memberRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessRuleException("RN-11", "Email already exists: " + request.email());
        }
        if (userAccountRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new BusinessRuleException("RN-11", "Username already exists: " + request.username());
        }
        Member member = new Member(request.documentNumber(), request.fullName(), request.email(), MemberStatus.ACTIVE,
                plan);
        Member saved = memberRepository.save(member);
        UserAccount account = new UserAccount(request.username(), passwordEncoder.encode(request.password()),
                Role.MEMBER, saved);
        saved.setUserAccount(userAccountRepository.save(account));
        return MemberResponse.from(saved);
    }

    @Override
    @Transactional
    public MemberResponse update(Long id, MemberUpdateRequest request) {
        Member member = findOrThrow(id);
        MembershipPlan plan = findPlanOrThrow(request.planId());
        memberRepository.findByEmailIgnoreCase(request.email())
                .ifPresent(existing -> {
                    if (!existing.getId().equals(id)) {
                        throw new BusinessRuleException("RN-11", "Email already exists: " + request.email());
                    }
                });
        member.setFullName(request.fullName());
        member.setEmail(request.email());
        member.setMembershipPlan(plan);
        return MemberResponse.from(member);
    }

    @Override
    @Transactional
    public MemberResponse suspend(Long id) {
        Member member = findOrThrow(id);
        member.setStatus(MemberStatus.SUSPENDED);
        return MemberResponse.from(member);
    }

    @Override
    @Transactional
    public MemberResponse activate(Long id) {
        Member member = findOrThrow(id);
        member.setStatus(MemberStatus.ACTIVE);
        return MemberResponse.from(member);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Member member = findOrThrow(id);
        if (bookingRepository.existsByMemberId(id)) {
            throw new BusinessRuleException("RN-12", "Cannot delete a member with bookings");
        }
        userAccountRepository.findByMemberId(id).ifPresent(account -> userAccountRepository.delete(account));
        memberRepository.delete(member);
    }

    @Override
    @Transactional(readOnly = true)
    public ConsumptionResponse consumption(Long id, String month) {
        SecurityUtils.requireOwnMemberData(id);
        Member member = findOrThrow(id);
        YearMonth yearMonth;
        try {
            yearMonth = YearMonth.parse(month);
        } catch (RuntimeException ex) {
            throw new BadRequestException("month must have format yyyy-MM");
        }
        List<Booking> bookings = bookingRepository
                .findByMemberIdAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(id,
                        yearMonth.atDay(1).atStartOfDay(), yearMonth.plusMonths(1).atDay(1).atStartOfDay())
                .stream().filter(b -> CONSUMING_STATUSES.contains(b.getStatus())).toList();
        long usedMinutes = bookings.stream().mapToLong(b -> Duration.between(b.getStartTime(), b.getEndTime()).toMinutes())
                .sum();
        BigDecimal usedHours = BigDecimal.valueOf(usedMinutes).divide(BigDecimal.valueOf(60), 2,
                RoundingMode.HALF_UP);
        BigDecimal included = BigDecimal.valueOf(member.getMembershipPlan().getIncludedHoursPerMonth());
        BigDecimal remaining = included.subtract(usedHours).max(BigDecimal.ZERO);
        BigDecimal overage = usedHours.subtract(included).max(BigDecimal.ZERO);
        return new ConsumptionResponse(id, month, included, usedHours, remaining, overage);
    }

    private MembershipPlan findPlanOrThrow(Long id) {
        return planRepository.findById(id).orElseThrow(() -> new NotFoundException("MembershipPlan", id));
    }

    private Member findOrThrow(Long id) {
        return memberRepository.findById(id).orElseThrow(() -> new NotFoundException("Member", id));
    }
}
