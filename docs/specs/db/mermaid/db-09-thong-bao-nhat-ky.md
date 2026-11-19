| Bảng cha | Bảng con | Khóa ngoại ở bảng con | Quan hệ |
|---|---|---|---|
| tblNotificationTemplate | tblNotification | NotificationTemplateId | 1 - 0..* |
| tblPassenger | tblNotification | PassengerId | 1 - 0..*, khóa ngoại có thể trống |
| tblPassenger | tblNotificationPreference | PassengerId | 1 - 0..* |
