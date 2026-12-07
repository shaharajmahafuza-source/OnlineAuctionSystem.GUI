ONLINE AUCTION SYSTEM - DEMO EMAIL / OTP
========================================
No real email is used. No Gmail, internet, or environment variables needed.

When an OTP "email" is sent, it is printed in the console inside a box
labelled [DEMO INBOX]. Copy the 6-digit code from there.

REGISTRATION: enter username, any email (e.g. test@example.com), password,
role -> OTP appears in console -> enter it -> account saved to users.txt.

FORGOT PASSWORD: enter username -> OTP is "sent" to the email stored for
that user -> enter OTP -> set new password.
Older accounts with no email can link any email during recovery.

OTP rules: 6 digits, expires in 5 minutes, max 3 attempts, single use.

users.txt format: username,password,role,email
(Passwords are plain text - fine for a demo, not for real use.)
