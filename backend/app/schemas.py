from pydantic import BaseModel, Field


class LoginRequest(BaseModel):
    account: str
    loginMethod: str = Field(..., pattern="^(code|password|face)$")
    credential: str | None = None
    role: str | None = None


class LoginResponseData(BaseModel):
    userId: int
    name: str
    role: str
    phone: str | None = None
    token: str
    fontScale: float = 1.0
    avatar: str | None = None
    bindElderIdList: list[int] = []


class FaceLoginRequest(BaseModel):
    account: str
    role: str


class BindFamilyRequest(BaseModel):
    elderAccount: str


class UserProfileResponse(BaseModel):
    name: str
    age: int | None = None
    address: str | None = None
    emergencyContactName: str | None = None
    emergencyContactPhone: str | None = None
    fontScale: float = 1.0


class UserFontScaleUpdateRequest(BaseModel):
    fontScale: float = Field(..., ge=1.0, le=1.3)


class ServiceOut(BaseModel):
    id: int
    name: str
    category: str
    price: float
    desc: str
    duration: str
    status: str
    rating: float
    distance: float


class StaffOut(BaseModel):
    staffId: int
    name: str
    score: float
    distance: float
    serviceCount: int
    tags: list[str]


class BookingCreateRequest(BaseModel):
    serviceId: int
    scheduleTime: str
    address: str
    remark: str | None = None


class BookingUpdateRequest(BaseModel):
    scheduleTime: str | None = None
    address: str | None = None
    remark: str | None = None


class BookingOut(BaseModel):
    bookingId: int
    bookingNo: str
    serviceName: str
    scheduleTime: str
    address: str
    remark: str | None
    status: str


class BookingDetailOut(BookingOut):
    statusTimeline: list[dict]
    staffInfo: dict | None = None


class HealthRecordCreateRequest(BaseModel):
    date: str
    bloodPressureHigh: int | None = None
    bloodPressureLow: int | None = None
    heartRate: int | None = None
    bloodSugar: float | None = None


class HealthThresholdRequest(BaseModel):
    bpHighMax: int = 140
    bpLowMax: int = 90
    sugarMax: float = 7.8
    hrMax: int = 100


class HealthRecordOut(BaseModel):
    recordId: int
    date: str
    bloodPressureHigh: int | None = None
    bloodPressureLow: int | None = None
    heartRate: int | None = None
    bloodSugar: float | None = None
    level: str
    alertFlag: bool


class MessageOut(BaseModel):
    messageId: int
    type: str
    title: str
    content: str
    isRead: bool
    createdAt: str
    targetRole: str


class SosRequest(BaseModel):
    locationText: str
    healthSummary: str
    contactTargets: list[str] = []


class SosOut(BaseModel):
    sosId: int
    locationText: str
    contactTargets: list[str]
    healthSummary: str
    status: str
    createdAt: str


class ChatSendRequest(BaseModel):
    staffAccount: str
    content: str


class ChatOut(BaseModel):
    chatId: int
    senderRole: str
    content: str
    createdAt: str


class ReviewCreateRequest(BaseModel):
    bookingId: int
    score: int = Field(..., ge=1, le=5)
    comment: str | None = None


class TraceOut(BaseModel):
    traceId: int
    staffName: str
    serviceContent: str
    serviceDuration: str
    photoList: list[str]
    reviewScore: float


class AdminServiceCreateRequest(BaseModel):
    name: str
    category: str
    price: float
    desc: str
    duration: str = "60min"


class AdminServiceUpdateRequest(BaseModel):
    name: str | None = None
    category: str | None = None
    price: float | None = None
    desc: str | None = None
    duration: str | None = None
    status: str | None = None


class AdminDashboardOut(BaseModel):
    pendingStaffCount: int
    serviceCount: int
    adminMessageCount: int
