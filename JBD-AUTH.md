# JBD password authentication notes

## Implemented read-only flow

The monitor keeps its existing first three `0x03` / `0x04` read requests. A normal notification means the board is responding, so the app continues its existing parser without starting authentication. Only after three silent reads does the app send the JBD application-key probe.

The `FF AA` frames use `FF AA CMD LEN DATA CHECKSUM`; the checksum is the low byte of the sum beginning at `CMD`. A response indicating that a password is required opens a foreground-only prompt. The app then requests a random byte and sends a per-connection user-password response using the selected BLE address bytes. On success it resumes only the existing JBD read commands (`0x03` and `0x04`).

The password is not persisted. The prompt suppresses autofill and personalized keyboard learning, clears on submit or dismissal, and uses a secure dialog. Reconnect requires another entry. Android bond PIN handling remains a separate OS-managed flow.

## Compatibility boundary

The implementation follows the public community reference in [ESPHome's JBD BLE component](https://github.com/syssi/esphome-jbd-bms/blob/main/components/jbd_bms_ble/jbd_bms_ble.cpp). This is not a JBD vendor protocol specification. The S61 build has only synthetic offline tests; no physical board or emulator verified the model-specific password length, address-byte order, firmware responses, or whether a particular board requires a higher access level. Do not infer support for an untested model from the generic `FF00/FF01/FF02` service.

The upstream component continues to a separate root-password phase after the user password. CellFloat deliberately does not include that device-level credential or send write/configuration commands. If a board accepts the user password but returns a nonzero status for the read-only query, the app reports that the model/firmware access level needs confirmation.
