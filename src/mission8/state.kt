package mission8

// 1. 상태 정의
enum class State {
    IDLE, INVITED, ACCEPTED, AUTH_REQUESTED, REDIRECTING, CANCELLING,
    ESTABLISHED, FAILED, REDIRECTED, CANCELLED, CLOSING, TERMINATED
}

// 2. 이벤트 정의
sealed class Event {
    abstract val valueIdentifier: Any?

    open val eventName: String
        get() = when (this) {
            is Response -> "Response(${this.code})"
            is OkWithContext -> "OkWithContext(200 ${this.context})"
            else -> this::class.simpleName ?: "UnknownEvent"
        }
}

object INVITE : Event() { override val valueIdentifier: Any? = null }
object CANCEL : Event() { override val valueIdentifier: Any? = null }
object ACK : Event() { override val valueIdentifier: Any? = null }
object BYE : Event() { override val valueIdentifier: Any? = null }
object Timeout : Event() { override val valueIdentifier: Any? = null }

data class Response(val code: Int) : Event() {
    override val valueIdentifier: Any? = code
    val is1xx: Boolean get() = code in 100..199
    val is200: Boolean get() = code == 200
    val is3xx: Boolean get() = code in 300..399
    val is4xx6xx: Boolean get() = code in 400..699
    val is407: Boolean get() = code == 407
    val is487: Boolean get() = code == 487
    override fun toString(): String = "Response($code)"
}

data class OkWithContext(val context: String) : Event() {
    override val valueIdentifier: Any? = context
    val isCancelContext: Boolean get() = context == "CANCEL"
    val isByeContext: Boolean get() = context == "BYE"
    override fun toString(): String = "OkWithContext(200 $context)"
}


//
data class TransitionKey(
    val fromState: State,
    val eventType: Class<out Event>,
    val eventValueIdentifier: Any?
)


// 전환 규칙 데이터 타입
data class TransitionRule(
    val fromState: State,
    val eventType: Class<out Event>,
    val toState: State
)

// 상태머신
class StateMachine(initialState: State) {
    var currentState: State = initialState
        private set

    // 이제 전환 규칙을 private val로 선언하고, init 블록에서 초기화합니다.
    private val transitions: MutableMap<TransitionKey, TransitionRule> = mutableMapOf()

    // 전환 규칙 정의
    init {
        // addTransition 헬퍼 함수를 사용하여 규칙을 추가 (내부적으로)
        // From: IDLE
        addInternalTransition(State.IDLE, INVITE, State.INVITED)

        // From: INVITED
        addInternalTransition(State.INVITED, Response(200), State.ACCEPTED) // INVITED -- 200 --> ACCEPTED
        addInternalTransition(State.INVITED, Response(407), State.AUTH_REQUESTED) // INVITED -- 407 --> AUTH_REQUESTED
        addInternalTransition(State.INVITED, CANCEL, State.CANCELLING) // INVITED -- CANCEL --> CANCELLING
        addInternalTransition(State.INVITED, Timeout, State.FAILED) // INVITED -- <timeout> --> FAILED
        addInternalTransition(State.INVITED, ACK, State.ACCEPTED) // INVITED -- ACK --> ACCEPTED (이전 다이어그램에 있었으나 이번에는 주석 처리)

        // --- INVITED 상태의 범위 기반 Response 처리 ---
        addInternalTransition(State.INVITED, Response(100) /*더미값*/, State.INVITED, "1xx")
        // 3xx 응답 (300-399) -> REDIRECTING
        addInternalTransition(State.INVITED, Response(300) /*더미값*/, State.REDIRECTING, "3xx")
        // 4xx-6xx 응답 (400-699, 407 제외) -> FAILED
        addInternalTransition(State.INVITED, Response(400) /*더미값*/, State.FAILED, "4xx6xx_others")

        // From: AUTH_REQUESTED
        addInternalTransition(State.AUTH_REQUESTED, ACK, State.INVITED)

        // From: ACCEPTED
        addInternalTransition(State.ACCEPTED, ACK, State.ESTABLISHED)
        addInternalTransition(State.ACCEPTED, CANCEL, State.CANCELLING)

        // From: REDIRECTING
        addInternalTransition(State.REDIRECTING, ACK, State.REDIRECTED)
        addInternalTransition(State.REDIRECTING, INVITE, State.REDIRECTED) // 재전송 INVITE
        addInternalTransition(State.REDIRECTING, Timeout, State.FAILED)

        // From: CANCELLING
        addInternalTransition(State.CANCELLING, OkWithContext("CANCEL"), State.CANCELLED)

        // From: CANCELLED
        addInternalTransition(State.CANCELLED, Response(487), State.FAILED)

        // From: FAILED
        addInternalTransition(State.FAILED, ACK, State.TERMINATED)

        // From: ESTABLISHED
        addInternalTransition(State.ESTABLISHED, BYE, State.CLOSING)

        // From: CLOSING
        addInternalTransition(State.CLOSING, BYE, State.CLOSING)
        addInternalTransition(State.CLOSING, OkWithContext("BYE"), State.TERMINATED)

        // From: TERMINATED
        addInternalTransition(State.TERMINATED, ACK, State.FAILED) // TERMINATED -- ACK --> FAILED
        addInternalTransition(State.TERMINATED, Response(487), State.FAILED) // TERMINATED -- 487 --> FAILED
    }

    // 내부에서 규칙 추가 시 사용하는 메소드
    private fun addInternalTransition(fromState: State, event: Event, toState: State, customIdentifier: Any? = null) {
        // valueIdentifier가 이미 Event 객체에 정의되어 있으므로 customIdentifier가 있는 경우에만 사용
        val finalIdentifier = customIdentifier ?: event.valueIdentifier
        val key = TransitionKey(fromState, event::class.java, finalIdentifier)
        transitions[key] = TransitionRule(fromState, event::class.java, toState)
    }

    // 단일 이벤트 처리 메소드
    fun processEvent(event: Event) {
        val preciseKey = TransitionKey(currentState, event::class.java, event.valueIdentifier)
        var rule: TransitionRule? = transitions[preciseKey]

        // 정수형으로 입력되는 이벤트 처리
        if (rule == null) {
            when (event) {
                is Response -> {
                    if (event.is1xx) {
                        rule = transitions[TransitionKey(currentState, Response::class.java, "1xx")]
                    } else if (event.is3xx) {
                        rule = transitions[TransitionKey(currentState, Response::class.java, "3xx")]
                    } else if (event.is4xx6xx && !event.is407) {
                        rule = transitions[TransitionKey(currentState, Response::class.java, "4xx6xx_others")]
                    }
                }
                else -> {}
            }

        }

        if (rule != null) {
            println("  -> 유효한 전환: ${rule.fromState.name} --(${event.eventName})--> ${rule.toState.name}")
            currentState = rule.toState
            println("  -> 새로운 상태: ${currentState.name}\n")
        } else {
            println("  -> ${currentState.name}에서 '${event.eventName}' (${event})에 대한 유효한 전환 규칙이 없습니다")
        }
    }

    // 복수 이벤트 처리
    fun processEvents(events: Array<Event>): Array<State> {
        val result: MutableList<State> = mutableListOf()
        for ((index, event) in events.withIndex()) {
            println("[$index/${events.size - 1}] 처리할 이벤트: '${event.eventName}'")
            processEvent(event)
            result.add(currentState)
        }
        return result.toTypedArray()
    }

}

// --- 6. 사용 예시 (main 함수) ---
fun main() {
    // StateMachine 생성 시 규칙이 자동으로 로드됩니다.
    val myFsm = StateMachine(State.IDLE)

    val eventsToProcess = arrayOf(
        INVITE,           // 현재: IDLE -> 목표: INVITED
        CANCEL,           // 현재: INVITED -> 목표: CANCELLING
        OkWithContext("CANCEL"), // 현재: CANCELLING -> 목표: CANCELLED
        Response(487),    // 현재: CANCELLED -> 목표: FAILED
        ACK               // 현재: FAILED -> 목표: TERMINATED
    )

    println(myFsm.processEvents(eventsToProcess).contentToString())
}