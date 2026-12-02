package examples.lowlevel;

import examples.SignIn;
import pro.mrpc.tradelocker.TradeLockerAccount;
import pro.mrpc.tradelocker.api.Bar;
import pro.mrpc.tradelocker.api.BarsRequest;
import pro.mrpc.tradelocker.api.CapabilitiesReply;
import pro.mrpc.tradelocker.api.Deal;
import pro.mrpc.tradelocker.api.HistoryReply;
import pro.mrpc.tradelocker.api.HistoryRequest;
import pro.mrpc.tradelocker.api.Instrument;

import java.time.Duration;

/** Raw messages: capabilities, instruments, bars and deals. */
public final class LowLevelExample {

    private LowLevelExample() {
    }

    public static void run(String apiKey) {
        try (TradeLockerAccount account = SignIn.account(apiKey)) {
            try {
                if (!SignIn.connect(account)) {
                    return;
                }
                show(account);
            } finally {
                SignIn.disconnect(account);
            }
        }
    }

    private static void show(TradeLockerAccount account) {
        CapabilitiesReply capabilities = account.getCapabilities();
        System.out.println(capabilities.getProvider() + ", order types " + capabilities.getOrderTypesList());
        long now = System.currentTimeMillis();

        if (account.symbols().getInstrumentsCount() == 0) {
            System.out.println("This account has no instruments.");
            return;
        }
        Instrument first = account.symbols().getInstruments(0);
        System.out.println(first.getName() + " digits " + first.getDigits() + ", smallest quantity " + TradeLockerAccount.dec(first.getMinQuantity()) + " units");

        // limit is 1 to 1000 and required; at most 31 days per request.
        BarsRequest bars = BarsRequest.newBuilder().setSymbolId(first.getId()).setPeriod("H1")
                .setFromMs(now - Duration.ofDays(5).toMillis()).setToMs(now).setLimit(10).build();
        for (Bar bar : account.bars(bars).getBarsList()) {
            System.out.println(bar.getTimestampMs() + " " + bar.getOpen().getValue() + " -> " + bar.getClose().getValue());
        }

        HistoryRequest lastWeek = HistoryRequest.newBuilder().setFromMs(now - Duration.ofDays(7).toMillis()).setToMs(now).setLimit(100).build();
        HistoryReply history = account.history(lastWeek);
        System.out.println("deals cover " + history.getCoverage() + (history.getHasMore() ? ", and there are more" : ""));
        for (Deal deal : history.getDealsList()) {
            System.out.println("deal " + deal.getId() + " " + deal.getSide() + " " + deal.getQuantity().getValue() + " at " + deal.getPrice().getValue());
        }
    }
}
