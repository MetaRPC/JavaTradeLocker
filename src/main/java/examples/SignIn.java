package examples;

import pro.mrpc.tradelocker.TradeLockerAccount;
import pro.mrpc.tradelocker.api.ProviderAccount;
import pro.mrpc.tradelocker.exceptions.ApiException;

import java.util.List;
import java.util.Scanner;

/** Signs in with settings from environment variables, shows the accounts, lets you choose a demo account and connects it. */
public final class SignIn {

    private SignIn() {
    }

    /** MRPC_GRPC_SERVER and MRPC_CONNECTION_ID are optional: another endpoint, and a GUID to use the same connection on every run. */
    public static TradeLockerAccount account(String apiKey) {
        return new TradeLockerAccount(apiKey, setting("MRPC_GRPC_SERVER"), setting("MRPC_CONNECTION_ID"));
    }

    /** False when there is no account to connect. An open connection costs money until {@link #disconnect}. */
    public static boolean connect(TradeLockerAccount account) {
        account.authenticateWithPassword(need("TRADELOCKER_EMAIL"), need("TRADELOCKER_PASSWORD"), need("TRADELOCKER_SERVER"));
        ProviderAccount chosen = choose(account.getAccounts());
        if (chosen == null) {
            return false;
        }
        account.connect(chosen.getAccountId());
        return true;
    }

    private static ProviderAccount choose(List<ProviderAccount> accounts) {
        if (accounts.isEmpty()) {
            System.out.println("This sign-in has no account.");
            return null;
        }
        for (int i = 0; i < accounts.size(); i++) {
            ProviderAccount a = accounts.get(i);
            System.out.println((i + 1) + ") " + a.getAccountNumber() + " " + a.getName() + " " + a.getCurrency() + (a.getLive() ? " LIVE" : " demo"));
        }
        System.out.print("Which account (1-" + accounts.size() + ")? ");
        Scanner in = new Scanner(System.in);
        String answer = in.hasNextLine() ? in.nextLine().trim() : "";
        ProviderAccount chosen = answer.matches("[0-9]{1,4}") && Integer.parseInt(answer) >= 1 && Integer.parseInt(answer) <= accounts.size()
                ? accounts.get(Integer.parseInt(answer) - 1) : null;
        if (chosen == null) {
            System.out.println("No account chosen.");
        } else if (chosen.getLive()) {
            System.out.println("These examples use demo accounts only.");
            return null;
        }
        return chosen;
    }

    /** Closes every connection this program opened: each one costs money until then. Call it in a finally block. */
    public static void disconnect(TradeLockerAccount account) {
        for (String id : account.getConnectionIds()) {
            try {
                account.disconnect(id);
            } catch (ApiException e) {
                System.out.println("WARNING: connection " + id + " may still be open and cost money: " + e.getCode());
            }
        }
    }

    /** A system property, else an environment variable; null when it is not set. */
    public static String setting(String name) {
        String value = System.getProperty(name, System.getenv(name));
        return value == null || value.isBlank() ? null : value;
    }

    private static String need(String name) {
        String value = setting(name);
        if (value == null) {
            throw new IllegalStateException("Set the environment variable " + name);
        }
        return value;
    }
}
