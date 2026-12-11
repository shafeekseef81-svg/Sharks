# T3-03 test design: administrator login (Mohamed Zereny)

This document holds Mohamed's share of the Assignment 6 tests, in the fields the brief requires. It is material for `iteration3_tests_Sharks`, and Mohamed reviews and confirms it before it goes into the report.
- **White Box:** 3 tests (proposed split 3/3/2; pending team approval).
- **Black Box:** 2 tests (proposed split 2/3/3).
- **JUnit:** the 14 unit tests of the chosen class, `AdminAuthenticator`.

The code under test is on branch `feature/mohamed/T3-03-admin-auth`, in `Iteration3/src/Model/`.

**Status of every test below: designed and automated as JUnit. All passed on 08/12/2026 (`Iteration3/test.sh`: 745/745).**

---

## White Box

### WB-M-01: the 3rd consecutive failure locks the login

- **Description:** a wrong password, when two failures came just before it, locks the login.
- **Code under test:** `AdminAuthenticator.login`, lines 89–112. It has 3 decisions, within the brief's limit of 5 logical operations. The listing joins short consecutive statements onto one line (98–99, 104–105) and leaves out the comment on line 95.

```java
89  public LoginResult login(String username, char[] password) {
90      try {
91          long now = clock.getAsLong();                                   // N1
92          if (now < lockedUntil) {                                        // D1
93              return LoginResult.LOCKED;                                  // N2
94          }
96          boolean match = account.username().equals(username)             // N3
                            & hasher.matches(password, account);
97          if (match) {                                                    // D2
98              failures = 0; sessionActive = true;                         // N4
100             return LoginResult.SUCCESS;
101         }
102         failures++;                                                     // N5
103         if (failures >= MAX_FAILED_ATTEMPTS) {                          // D3
104             failures = 0; lockedUntil = now + LOCKOUT_MILLIS;           // N6
106             return LoginResult.LOCKED;
107         }
108         return LoginResult.FAILED;                                      // N7
109     } finally {
110         wipe(password);                                                 // N8 (always runs)
111     }
112 }
```

- **Control-flow graph:**

```mermaid
flowchart TD
    N1["N1: now = clock"] --> D1{"D1: now < lockedUntil?"}
    D1 -- T --> N2["N2: return LOCKED"]
    D1 -- F --> N3["N3: match = user & password"]
    N3 --> D2{"D2: match?"}
    D2 -- T --> N4["N4: reset, session, return SUCCESS"]
    D2 -- F --> N5["N5: failures++"]
    N5 --> D3{"D3: failures >= 3?"}
    D3 -- T --> N6["N6: lock 30 s, return LOCKED"]
    D3 -- F --> N7["N7: return FAILED"]
    N2 --> N8["N8: wipe password, exit"]
    N4 --> N8
    N6 --> N8
    N7 --> N8
```

- **Coverage type:** branch coverage. This test covers **D1-F, D2-F and D3-T**. WB-M-02 and JU-M-01/02 cover the other three edges (see below).
- **Test case:**
  - **Input:** account `admin` / `Secret123`; clock at 1,000,000 ms; `failures` = 2 (two earlier wrong passwords); call `login("admin", "Wrong9999")`.
  - **Expected output:** `LOCKED`. `isLocked()` is true, `lockRemainingMillis()` is 30,000, there is no session, and the password array is all `'\0'`.
  - **Path:** N1 → D1 (F) → N3 → D2 (F) → N5 → D3 (T) → N6 → N8.
- **Developer:** Mohamed Zereny.
- **Automated as:** JU-M-06.

### WB-M-02: an attempt while locked is refused without checking the credentials

- **Description:** during the lock, even the right password is refused, and the attempt is not counted.
- **Code under test:** the same `login` method and CFG as WB-M-01.
- **Coverage type:** branch coverage. This test covers **D1-T**, the edge WB-M-01 does not cover.
- **Test case:**
  - **Input:** after WB-M-01 the clock moves on by 10,000 ms; call `login("admin", "Secret123")`, the right password.
  - **Expected output:** `LOCKED`. There is no session, `lockRemainingMillis()` is 20,000, and `consecutiveFailures()` stays 0.
  - **Path:** N1 → D1 (T) → N2 → N8.
- **Developer:** Mohamed Zereny.
- **Automated as:** JU-M-07.

The remaining edges, **D2-T** (N4, success) and **D3-F** (N7, failure under the limit), are covered by JU-M-01 and JU-M-02. Together the three tests give 100% branch coverage of `login`.

### WB-M-03: a password without a letter is rejected

- **Description:** the policy reports a missing letter in an 8-character password made only of digits.
- **Code under test:** `PasswordPolicy.problem`, lines 34–48. It has 5 logical operations: `||`, the `for` loop, `if (!letter)`, the ternary on `digit`, and the `<` inside D1.

```java
34  public static String problem(char[] password) {
35      if (password == null || password.length < MIN_LENGTH) {   // D1 (two conditions)
36          return TOO_SHORT;                                      // N2
37      }
38      boolean letter = false;                                    // N3
39      boolean digit = false;
40      for (char c : password) {                                  // D2 (loop: more characters?)
41          letter |= Character.isLetter(c);                       // N4
42          digit |= Character.isDigit(c);
43      }
44      if (!letter) {                                             // D3
45          return NO_LETTER;                                      // N5
46      }
47      return digit ? null : NO_DIGIT;                            // D4 -> N6 (null) / N7 (NO_DIGIT)
48  }
```

- **Control-flow graph:**

```mermaid
flowchart TD
    D1{"D1: null or length < 8?"} -- T --> N2["N2: return TOO_SHORT"]
    D1 -- F --> N3["N3: letter = digit = false"]
    N3 --> D2{"D2: another character?"}
    D2 -- T --> N4["N4: update letter, digit"]
    N4 --> D2
    D2 -- F --> D3{"D3: no letter?"}
    D3 -- T --> N5["N5: return NO_LETTER"]
    D3 -- F --> D4{"D4: digit?"}
    D4 -- T --> N6["N6: return null"]
    D4 -- F --> N7["N7: return NO_DIGIT"]
```

- **Coverage type:** branch coverage. This test covers **D1-F, D2-T (8 times), D2-F and D3-T**.
- **Test case:**
  - **Input:** `problem("12345678")`.
  - **Expected output:** `NO_LETTER` ("The password must contain at least one letter.").
  - **Path:** D1 (F) → N3 → [D2 (T) → N4] × 8 → D2 (F) → D3 (T) → N5.
- **Developer:** Mohamed Zereny.
- **Automated as:** `PasswordPolicyTest.aPasswordWithoutALetterIsRejected`.

---

## Black Box

### BB-M-01: password policy (NFR-16)

- **Description:** the system accepts a new administrator password only if it meets the policy.
- **Requirement (SRS NFR-16, full text):** "The administrator password shall contain at least 8 characters, including a letter and a digit, and shall be stored only as a salted PBKDF2 hash."
- **Equivalence classes:**

| Input condition | Valid classes | Invalid classes |
|---|---|---|
| Length | EC1: 8 or more characters | EC2: 0–7 characters, or no password |
| Letters | EC3: at least one letter | EC4: no letter |
| Digits | EC5: at least one digit | EC6: no digit |

- **Test case:**
  - **Input:** create the account `admin` with the password `abcdefg1`.
  - **Expected output:** the account is created. It stores a 16-byte salt and a 32-byte hash that do not contain the password, and `matches("abcdefg1")` is true.
  - **Class of each input value:** length 8 → **EC1** (its lower boundary); letters `abcdefg` → **EC3**; digit `1` → **EC5**.
- **Developer:** Mohamed Zereny.
- **Automated as:** `PasswordPolicyTest.eightCharactersAreAccepted` and `PasswordHasherTest.anAccountKeepsOnlyUsernameSaltAndHash`.

### BB-M-02: lockout after 3 failed attempts (NFR-17)

- **Description:** after three wrong passwords in a row, the right password is refused until 30 seconds have passed.
- **Requirement (SRS NFR-17, full text):** "After 3 consecutive failed login attempts, login shall be disabled for 30 seconds."
- **Equivalence classes:**

| Input condition | Classes |
|---|---|
| Consecutive failures before the attempt | EC1: 0–2 (login allowed) · EC2: 3 or more (login disabled) |
| Time since the lock started | EC3: under 30 s (still disabled) · EC4: 30 s or more (enabled again) |
| Credentials of the attempt | EC5: correct · EC6: wrong username or password |

- **Test case:**
  - **Input:** 3 logins with `admin` / `Wrong9999`; the clock moves on 29,999 ms; then a login with `admin` / `Secret123`.
  - **Expected output:** the last login is refused with `LOCKED` and "Too many failed attempts. Login is disabled for 30 seconds."; there is no session.
  - **Class of each input value:** 3 failures → **EC2**; 29,999 ms → **EC3** (just under its upper boundary); `admin` / `Secret123` → **EC5**.
- **Developer:** Mohamed Zereny.
- **Automated as:** JU-M-08, which also checks the boundary at exactly 30,000 ms.

---

## JUnit: the chosen class `AdminAuthenticator` (`test/Model/AdminAuthenticatorTest.java`)

All 15 tests ran on 11/12/2026 (JU-M-01..14 also on 08/12/2026). "Actual value" is what the run produced.

| Test ID | Description | Expected value | Actual value | Result | Developer |
|---|---|---|---|---|---|
| JU-M-01 | Right username and password (FR-51) | `SUCCESS`, session open | `SUCCESS`, session open | pass | Mohamed Zereny |
| JU-M-02 | Wrong password (FR-53) | `FAILED`, general error, no session | as expected | pass | Mohamed Zereny |
| JU-M-03 | Wrong username, right password (FR-53) | `FAILED`, same general error | as expected | pass | Mohamed Zereny |
| JU-M-04 | Empty or missing input (NFR-11) | `FAILED` twice, counted, no exception | as expected | pass | Mohamed Zereny |
| JU-M-05 | Boundary: 2 failures (NFR-17) | not locked; 3rd attempt with the right password succeeds | as expected | pass | Mohamed Zereny |
| JU-M-06 | Boundary: 3rd failure (NFR-17) | `LOCKED`, 30,000 ms remaining | as expected | pass | Mohamed Zereny |
| JU-M-07 | Right password while locked (NFR-17) | `LOCKED`, no session, 20,000 ms remaining | as expected | pass | Mohamed Zereny |
| JU-M-08 | Boundary: 29,999 ms and 30,000 ms (NFR-17) | locked (1 ms left), then unlocked and `SUCCESS` | as expected | pass | Mohamed Zereny |
| JU-M-09 | Attempts during the lock are not counted; count restarts (NFR-17) | 0 failures after the lock; locks again after 3 new failures | as expected | pass | Mohamed Zereny |
| JU-M-10 | A success resets the count (NFR-17) | 2 + success + 2 failures → not locked | as expected | pass | Mohamed Zereny |
| JU-M-11 | Logout ends the session (FR-54, NFR-15) | `requireSession()` throws after logout | as expected | pass | Mohamed Zereny |
| JU-M-12 | The password array is wiped | all characters `'\0'` after login | as expected | pass | Mohamed Zereny |
| JU-M-13 | Password change rules (FR-55, NFR-16) | refused without a session, with a wrong current password, and for a weak new one | as expected | pass | Mohamed Zereny |
| JU-M-14 | After a change (FR-55, FR-65) | new salt; old password `FAILED`; new one `SUCCESS` | as expected | pass | Mohamed Zereny |
| JU-M-15 | The new password is in force only once saved (FR-55, NFR-11) | saved account = account in force; a failing save rethrows and keeps the old password, which still logs in | as expected | pass | Mohamed Zereny |

**Supporting tests, not counted in the 10+:** `PasswordPolicyTest` (7 tests: lengths 7/8/9, no letter, no digit, symbols, missing) and `PasswordHasherTest` (7 tests: what is stored, salts differ, matching, determinism, weak password, immutability, the predefined account).

**Not done yet:**
- The login **screen** (manual and paint test), which comes with the View part of T3-03.
- Black Box test BB FR-60 (keep at least 30 questions), which waits for T3-01 and T3-04.

AI assistance: Claude (Anthropic) helped write this code, its tests and this document (SRS R-8, SDP [9]). Mohamed reviews every test and must be able to explain each one.
