# Sign-in

Signing in gives you a **grant**. A grant can hold several broker accounts. You then connect one of them.

!!! danger "An open connection costs money until you disconnect it"
    The first hour is the minimum. Ending your program does not stop it. See [Billing and trial](billing.md).

```java
account.authenticateWithPassword("you@example.com", "your_password", "YOUR-SERVER");
```

Use the e-mail, password and server name of your TradeLocker login. The SDK sends the password once and does not keep it.

## Choose an account

```java
for (ProviderAccount a : account.getAccounts()) {
    System.out.println(a.getAccountId() + " " + a.getAccountNumber() + " " + a.getName() + " " + a.getCurrency() + (a.getLive() ? " LIVE" : " demo"));
}
account.connect(chosenAccountId);
```

Show the list and let the user choose. The list can be empty.

## Keep the connection

- `account.getGrantId()` is the grant. Store it and use `account.connect(accountId, grantId)` on the next run. No new sign-in is needed.
- `account.getId()` is the newest connection. Give a GUID to the constructor to use the same connection on every run. Without one, every `connect` makes a new one. A trial ignores your GUID. After a disconnect the same GUID can be used for another account: streams and operations of the first account then end with `CONNECTION_CHANGED`, and the symbol list is read again.
- `account.getConnectionIds()` lists every connection that is still open. Connecting again does not close the earlier one.
- `account.connectByToken()` checks the connection with that id and opens no new one.

Treat the grant, the connection id and the API key as secrets. Printing an account, service, sugar, stream, sign-in or error never shows them in full. These do show them, so keep them out of logs:

- the generated messages (`AuthenticationRequest`, `AuthenticationReply`, `ConnectionData`)
- JSON libraries that write every field of an object, and exceptions you serialise (`getConnectionId()` travels along)
- `FINE` logging of `io.grpc`, and the JDK option `jdk.httpclient.HttpClient.log`: both print request headers
