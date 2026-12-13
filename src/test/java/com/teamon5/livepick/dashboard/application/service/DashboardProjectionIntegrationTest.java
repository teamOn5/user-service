package com.teamon5.livepick.dashboard.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.msa.common.core.error.BusinessException;
import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventErrorCode;
import com.msa.common.event.EventJson;
import com.msa.common.event.order.OrderCanceledEvent;
import com.msa.common.event.order.OrderCreatedEvent;
import com.msa.common.event.order.OrderDeliveryUpdatedEvent;
import com.msa.common.event.order.OrderItemLine;
import com.msa.common.event.order.OrderPaidEvent;
import com.msa.common.event.shop.ShopSubscribedEvent;
import com.msa.common.event.shop.ShopUnsubscribedEvent;
import com.teamon5.livepick.dashboard.adapter.in.web.DashboardController;
import com.teamon5.livepick.dashboard.application.port.in.ApplyDashboardEventUseCase;
import com.teamon5.livepick.dashboard.application.port.in.CleanupProcessedEventUseCase;
import com.teamon5.livepick.dashboard.application.port.in.GetDashboardSummaryUseCase;
import com.teamon5.livepick.dashboard.application.view.DashboardSummaryView;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class DashboardProjectionIntegrationTest {

    private static final Instant T1 = Instant.parse("2026-12-10T01:00:00Z");
    private static final Instant T2 = Instant.parse("2026-12-10T02:00:00Z");
    private static final Instant T3 = Instant.parse("2026-12-10T03:00:00Z");
    private static final Instant T4 = Instant.parse("2026-12-10T04:00:00Z");

    @Autowired
    private ApplyDashboardEventUseCase apply;

    @Autowired
    private GetDashboardSummaryUseCase summary;

    @Autowired
    private CleanupProcessedEventUseCase cleanup;

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void 구독과_해지를_반영한다() {
        UUID account = UUID.randomUUID();
        UUID shopA = UUID.randomUUID();
        UUID shopB = UUID.randomUUID();

        apply.apply(json(new ShopSubscribedEvent(shopA, account, LocalDateTime.of(2026, 12, 10, 10, 0)), T1));
        apply.apply(json(new ShopSubscribedEvent(shopB, account, null), T1));
        apply.apply(json(new ShopUnsubscribedEvent(shopB, account, null), T2));

        assertEquals(1, summaryOf(account).subscribedShopCount());
    }

    @Test
    void 같은_이벤트를_두번_받아도_한번만_반영한다() {
        UUID account = UUID.randomUUID();
        UUID shop = UUID.randomUUID();
        String subscribed = json(new ShopSubscribedEvent(shop, account, null), T1);

        apply.apply(subscribed);
        apply.apply(json(new ShopUnsubscribedEvent(shop, account, null), T2));
        apply.apply(subscribed);

        assertEquals(0, summaryOf(account).subscribedShopCount());
    }

    @Test
    void 해지보다_늦게_도착한_구독_이벤트는_무시한다() {
        UUID account = UUID.randomUUID();
        UUID shop = UUID.randomUUID();

        apply.apply(json(new ShopUnsubscribedEvent(shop, account, null), T2));
        apply.apply(json(new ShopSubscribedEvent(shop, account, null), T1));

        assertEquals(0, summaryOf(account).subscribedShopCount());
    }

    @Test
    void 주문은_쇼핑몰별_배송_단위로_진행중을_센다() {
        UUID account = UUID.randomUUID();
        UUID order = UUID.randomUUID();
        UUID shopA = UUID.randomUUID();
        UUID shopB = UUID.randomUUID();

        apply.apply(json(paid(order, account, shopA, shopA, shopB), T1));
        assertSummary(account, 2, 2, 0);

        apply.apply(json(delivery(order, account, shopA, "IN_DELIVERY"), T2));
        assertSummary(account, 2, 1, 1);

        apply.apply(json(delivery(order, account, shopA, "DELIVERED"), T3));
        assertSummary(account, 1, 1, 0);
    }

    @Test
    void 전체_취소는_모든_배송을_취소하고_늦게_온_배송_이벤트는_무시한다() {
        UUID account = UUID.randomUUID();
        UUID order = UUID.randomUUID();
        UUID shopA = UUID.randomUUID();
        UUID shopB = UUID.randomUUID();

        apply.apply(json(paid(order, account, shopA, shopB), T1));
        apply.apply(json(canceled(order, account, shopA, shopB), T3));
        apply.apply(json(delivery(order, account, shopA, "IN_DELIVERY"), T2));

        assertSummary(account, 0, 0, 0);
    }

    @Test
    void 결제보다_취소를_먼저_받아도_진행중으로_세지_않는다() {
        UUID account = UUID.randomUUID();
        UUID order = UUID.randomUUID();
        UUID shop = UUID.randomUUID();

        apply.apply(json(canceled(order, account, shop), T2));
        apply.apply(json(paid(order, account, shop), T1));

        assertSummary(account, 0, 0, 0);
    }

    @Test
    void 대시보드에서_쓰지_않는_이벤트는_건너뛴다() {
        UUID account = UUID.randomUUID();
        UUID order = UUID.randomUUID();
        OrderCreatedEvent created = new OrderCreatedEvent(order.toString(), "ORD-1", account.toString(), "CART",
                "상품", 10_000L, 0L, 0L, 10_000L, List.of(line(UUID.randomUUID())), List.of(), T1);

        apply.apply(json(created, T1));

        assertSummary(account, 0, 0, 0);
    }

    @Test
    void 식별자_형식이_잘못된_이벤트는_재시도하지_않을_오류로_알린다() {
        OrderDeliveryUpdatedEvent broken = new OrderDeliveryUpdatedEvent(UUID.randomUUID().toString(),
                UUID.randomUUID().toString(), "not-a-uuid", UUID.randomUUID().toString(), "IN_DELIVERY",
                null, null, List.of(), T1);

        BusinessException ex = assertThrows(BusinessException.class, () -> apply.apply(json(broken, T1)));

        assertEquals(EventErrorCode.EVENT_DESERIALIZE_FAILED, ex.getErrorCode());
    }

    @Test
    void 처리_기록을_지운_뒤_다시_온_이벤트도_순서_비교로_막는다() {
        UUID account = UUID.randomUUID();
        UUID shop = UUID.randomUUID();
        String subscribed = json(new ShopSubscribedEvent(shop, account, null), T1);
        apply.apply(subscribed);
        apply.apply(json(new ShopUnsubscribedEvent(shop, account, null), T2));

        int deleted = cleanup.deleteProcessedBefore(Instant.now().plusSeconds(1));
        apply.apply(subscribed);

        assertTrue(deleted >= 2);

        assertEquals(0, summaryOf(account).subscribedShopCount());
    }

    @Test
    void 요약_API는_이벤트가_없는_계정에_0을_돌려준다() throws Exception {
        mockMvc.perform(get("/api/v1/profiles/me/dashboard/summary")
                        .header(DashboardController.ACCOUNT_ID_HEADER, UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subscribedShopCount").value(0))
                .andExpect(jsonPath("$.data.inProgressOrderCount").value(0))
                .andExpect(jsonPath("$.data.readyForShippingCount").value(0))
                .andExpect(jsonPath("$.data.inDeliveryCount").value(0));
    }

    @Test
    void 요약_API는_읽기_모델_숫자를_돌려준다() throws Exception {
        UUID account = UUID.randomUUID();
        apply.apply(json(new ShopSubscribedEvent(UUID.randomUUID(), account, null), T1));
        apply.apply(json(paid(UUID.randomUUID(), account, UUID.randomUUID()), T4));

        mockMvc.perform(get("/api/v1/profiles/me/dashboard/summary")
                        .header(DashboardController.ACCOUNT_ID_HEADER, account.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.subscribedShopCount").value(1))
                .andExpect(jsonPath("$.data.inProgressOrderCount").value(1))
                .andExpect(jsonPath("$.data.readyForShippingCount").value(1));
    }

    private void assertSummary(UUID account, long inProgress, long readyForShipping, long inDelivery) {
        DashboardSummaryView view = summaryOf(account);
        assertEquals(inProgress, view.inProgressOrderCount());
        assertEquals(readyForShipping, view.readyForShippingCount());
        assertEquals(inDelivery, view.inDeliveryCount());
    }

    private DashboardSummaryView summaryOf(UUID account) {
        return summary.get(AccountUuid.parse(account.toString()));
    }

    private static String json(com.msa.common.event.EventPayload payload, Instant occurredAt) {
        return EventJson.toJson(EventEnvelope.of(payload, occurredAt));
    }

    private static OrderPaidEvent paid(UUID order, UUID account, UUID... shops) {
        return new OrderPaidEvent(order.toString(), "ORD-1", account.toString(), UUID.randomUUID().toString(),
                10_000L, lines(shops), List.of(), T1);
    }

    private static OrderCanceledEvent canceled(UUID order, UUID account, UUID... shops) {
        return new OrderCanceledEvent(order.toString(), "ORD-1", account.toString(), "FULL", true,
                lines(shops), List.of(), 10_000L, "BUYER_REQUEST", UUID.randomUUID().toString(), T3);
    }

    private static OrderDeliveryUpdatedEvent delivery(UUID order, UUID account, UUID shop, String status) {
        return new OrderDeliveryUpdatedEvent(order.toString(), UUID.randomUUID().toString(), shop.toString(),
                account.toString(), status, "CJ", "1234", List.of(), T2);
    }

    private static List<OrderItemLine> lines(UUID... shops) {
        return java.util.Arrays.stream(shops).map(DashboardProjectionIntegrationTest::line).toList();
    }

    private static OrderItemLine line(UUID shop) {
        return new OrderItemLine(UUID.randomUUID().toString(), shop.toString(), UUID.randomUUID().toString(),
                null, 1, 10_000L, 10_000L, 0L, "LIVE", null, null);
    }
}
