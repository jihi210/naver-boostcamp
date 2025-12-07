## Mission 8. 유한 상태 머신 (Finite State Machine) 구현

### 1. 구현 목표 및 설계 의도
- 상태 전환 규칙과 상태 머신을 분리하여 OCP(Open-Closed Principle) 구조를 따라 설계했습니다.
- Kotlin의 sealed class와 enum class를 활용하여, 컴파일 시점에 이벤트와 상태가 유효한지  검증했습니다.
- 성능 최적화: 상태 전환 검색에 Map 자료구조를 사용하여, 규칙이 많아져도 O(1)의 시간복잡도로  다음 상태를 탐색하도록 구현했습니다.


### 2. 구조 및 구현 상세
  ####  A. 타입 안전성을 위한 설계 (Enum & Sealed Class)
   상태(State)는 고정된 상수 집합이므로 enum class로, 이벤트(Event)는 데이터를 포함하거나 계층 구조가 필요하므로 sealed class로 정의했습니다.

```Kotlin
// 상태 정의 (Enum)
enum class State {
IDLE, INVITED, ACCEPTED, AUTH_REQUESTED, ...
}

// 이벤트 정의 (Sealed Class) - 강력한 타입 제약
sealed class Event {
abstract val valueIdentifier: Any?
}
object INVITE : Event()
data class Response(val code: Int) : Event() // 데이터를 포함하는 이벤트
```

#### B. 상태 전환 머신 (StateMachine)
상태 전환 머신은 현재 상태와 입력된 이벤트를 키(Key)로 하여, 미리 정의된 규칙(Rule)에서 다음 상태를 찾아냅니다.
TransitionKey: (CurrentState, EventType, Identifier) 조합을 유니크 키로 사용합니다.
<br> Map Lookup: 복잡한 조건문 없이 transitions[key]를 통해 O(1) 속도로 전환 규칙을 찾습니다.

```Kotlin
// 상태 전환 규칙을 저장하는 Map
private val transitions: MutableMap<TransitionKey, TransitionRule> = mutableMapOf()

fun processEvent(event: Event) {
// 현재 상태와 이벤트로 규칙을 검색
val preciseKey = TransitionKey(currentState, event::class.java, event.valueIdentifier)
val rule = transitions[preciseKey]

    if (rule != null) {
        currentState = rule.toState // 상태 업데이트
    }
}
```
#### C. 범위 기반 이벤트 처리의 추상화
Response(4xx)와 같이 특정 범위의 이벤트를 처리해야 하는 경우를 고려하여 유연한 로직을 추가했습니다.
 또, 개별 코드가 아닌 1xx, 3xx, 4xx6xx_others와 같은 논리적 그룹 식별자를 통해 규칙을 일반화했습니다.

### 3. 배운 점 (Lessons Learned)
- 복잡한 요구사항을 '상태'와 '이벤트'라는 단위로 표현함으로써, 시스템을 단순화하고 시각화할 수 있었습니다.
- 유지 보수에 용이한 코드: 새로운 상태나 이벤트가 추가되더라도 엔진 코드를 수정할 필요 없이, init 블록의 규칙(Rule)만 추가하면 되는 구조를 만들며 객체 지향 설계의 장점을 다시 한 번 느꼈습니다.
