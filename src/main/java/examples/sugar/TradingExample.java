package examples.sugar;

import examples.SignIn;
import pro.mrpc.tradelocker.MarketResult;
import pro.mrpc.tradelocker.TradeLockerAccount;
import pro.mrpc.tradelocker.TradeLockerService;
import pro.mrpc.tradelocker.TradeLockerSugar;
import pro.mrpc.tradelocker.api.Command;
import pro.mrpc.tradelocker.api.CommandState;
import pro.mrpc.tradelocker.api.Instrument;
import pro.mrpc.tradelocker.api.Position;
import pro.mrpc.tradelocker.exceptions.ApiException;
import pro.mrpc.tradelocker.exceptions.TradeOutcomeUnknownException;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** On a DEMO account: opens the smallest market position, waits for the result, finds it, protects it and closes it. */
public final class TradingExample {

    private TradingExample() {
    }

    public static void run(String apiKey) {
        try (TradeLockerAccount account = SignIn.account(apiKey)) {
            try {
                if (SignIn.connect(account)) {
                    trade(new TradeLockerSugar(account));
                }
            } catch (TradeOutcomeUnknownException lost) {
                System.out.println("WARNING: " + lost.getMessage());
            } finally {
                SignIn.disconnect(account);
            }
        }
    }

    private static void trade(TradeLockerSugar sugar) {
        TradeLockerService service = sugar.getService();
        Instrument symbol = service.symbol("EURUSD");
        BigDecimal units = TradeLockerAccount.dec(symbol.getMinQuantity());
        if (units == null) {
            units = new BigDecimal("1000");
        }

        // Sent once. Waits until the broker is done, then looks for the position: COMPLETED alone does not mean "filled".
        MarketResult bought = sugar.buyMarketAndWait("EURUSD", units);
        Command buy = bought.command();
        System.out.println("buy: " + buy.getState() + " " + buy.getErrorCode());
        if (!bought.hasPosition()) {
            if (buy.getState() == CommandState.REJECTED || buy.getState() == CommandState.EXPIRED_BEFORE_DISPATCH) {
                System.out.println("The order was refused, nothing was opened.");
            } else {
                System.out.println("WARNING: no position was found, but one may be open. Check your account. Request id " + buy.getClientRequestId());
            }
            return;
        }
        Position position = bought.position();
        System.out.println("position " + position.getId() + ": " + bought.opened() + " of " + units + " units");

        try {
            protect(sugar, symbol, position);
        } catch (ApiException e) {
            System.out.println("not protected: " + e.getMessage());
        }

        Command close;
        try {
            close = sugar.close(position.getId());
        } catch (TradeOutcomeUnknownException lost) {
            close = service.resolveOutcome(lost); // only asks; never sends the close again
        }
        close = close == null ? null : service.waitForResult(close);
        System.out.println("close: " + (close == null ? "no record" : close.getState() + " " + close.getErrorCode()));
        if (service.positions("EURUSD").stream().anyMatch(p -> p.getId().equals(position.getId()))) {
            System.out.println("WARNING: position " + position.getId() + " is still open.");
        } else {
            System.out.println("closed");
        }
    }

    private static void protect(TradeLockerSugar sugar, Instrument symbol, Position position) {
        BigDecimal price = TradeLockerAccount.dec(position.getPrice());
        if (price == null) {
            price = sugar.getService().quote("EURUSD").bid();
        }
        if (price == null) {
            System.out.println("not protected: no price");
            return;
        }
        int digits = symbol.getDigits() > 0 ? symbol.getDigits() : 5;
        BigDecimal stopLoss = price.multiply(new BigDecimal("0.99")).setScale(digits, RoundingMode.HALF_UP);
        Command protect = sugar.getService().waitForResult(sugar.protect(position.getId(), stopLoss, null));
        System.out.println("stop loss " + stopLoss + ": " + protect.getState() + " " + protect.getErrorCode());
    }
}
