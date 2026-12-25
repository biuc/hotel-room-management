package com.hotel.frontdesk;

import com.hotel.frontdesk.entity.FrontDeskEntities.Bill;
import com.hotel.frontdesk.entity.FrontDeskEntities.CheckIn;
import com.hotel.frontdesk.entity.FrontDeskEntities.Payment;
import com.hotel.frontdesk.entity.FrontDeskEntities.RoomUse;
import com.hotel.frontdesk.mapper.FrontDeskMapper;
import com.hotel.frontdesk.service.FrontDeskService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 退房结算记账回归测试：结算按应收全额记 SETTLEMENT，
 * 押金整笔退回记 DEPOSIT_REFUND，营收（结算减退款）等于应收。
 */
class FrontDeskCheckoutTest {

    private Bill checkoutWithDeposit(String nightlyPrice, String deposit, List<Payment> inserted) {
        FrontDeskMapper mapper = mock(FrontDeskMapper.class);
        CheckIn checkIn = new CheckIn();
        checkIn.setCheckInId(1L);
        checkIn.setStatus("STAYING");
        when(mapper.findCheckIn(1L)).thenReturn(checkIn);

        RoomUse roomUse = new RoomUse();
        roomUse.setRoomUseId(1L);
        roomUse.setCheckInId(1L);
        roomUse.setRoomId(1L);
        roomUse.setStartTime(LocalDateTime.now().minusDays(2));
        roomUse.setNightlyPrice(new BigDecimal(nightlyPrice));
        when(mapper.listRoomUses(1L)).thenReturn(List.of(roomUse));
        when(mapper.listConsumptions(1L)).thenReturn(List.of());

        Payment depositPayment = new Payment();
        depositPayment.setCheckInId(1L);
        depositPayment.setPaymentType("DEPOSIT");
        depositPayment.setAmount(new BigDecimal(deposit));
        List<Payment> payments = new ArrayList<>(List.of(depositPayment));
        when(mapper.listPayments(1L)).thenAnswer(inv -> List.copyOf(payments));
        when(mapper.insertPayment(any())).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            payments.add(p);
            inserted.add(p);
            return 1;
        });

        return new FrontDeskService(mapper).checkout(1L, "WECHAT");
    }

    @Test
    void depositLessThanReceivable() {
        List<Payment> inserted = new ArrayList<>();
        Bill bill = checkoutWithDeposit("298", "500", inserted);
        // 2 晚房费 596，应收 596
        assertThat(bill.receivable()).isEqualByComparingTo("596");
        assertThat(inserted).hasSize(2);
        assertThat(inserted.get(0).getPaymentType()).isEqualTo("SETTLEMENT");
        assertThat(inserted.get(0).getAmount()).isEqualByComparingTo("596");
        assertThat(inserted.get(1).getPaymentType()).isEqualTo("DEPOSIT_REFUND");
        assertThat(inserted.get(1).getAmount()).isEqualByComparingTo("500");
        assertThat(bill.balance()).isEqualByComparingTo("0");
    }

    @Test
    void depositMoreThanReceivable() {
        List<Payment> inserted = new ArrayList<>();
        Bill bill = checkoutWithDeposit("149", "500", inserted);
        // 2 晚房费 298，应收 298，营收不应变成负数
        assertThat(bill.receivable()).isEqualByComparingTo("298");
        assertThat(inserted.get(0).getPaymentType()).isEqualTo("SETTLEMENT");
        assertThat(inserted.get(0).getAmount()).isEqualByComparingTo("298");
        assertThat(inserted.get(1).getPaymentType()).isEqualTo("DEPOSIT_REFUND");
        assertThat(inserted.get(1).getAmount()).isEqualByComparingTo("500");
        assertThat(bill.balance()).isEqualByComparingTo("0");
    }
}
