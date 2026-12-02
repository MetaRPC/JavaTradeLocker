package examples.services;

import examples.SignIn;
import pro.mrpc.tradelocker.TradeLockerAccount;
import pro.mrpc.tradelocker.TradeLockerService;

/** Balance and one price. */
public final class QuickStartExample {

    private QuickStartExample() {
    }

    public static void run(String apiKey) {
        try (TradeLockerAccount account = SignIn.account(apiKey)) {
            try {
                if (!SignIn.connect(account)) {
                    return;
                }
                TradeLockerService service = new TradeLockerService(account);
                System.out.println("balance " + service.balance() + ", equity " + service.equity() + "   (null = not available)");
                TradeLockerService.BidAsk price = service.quote("EURUSD");
                System.out.println("EURUSD " + price.bid() + " / " + price.ask());
            } finally {
                SignIn.disconnect(account);
            }
        }
    }
}
