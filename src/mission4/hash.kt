package mission4

import kotlin.math.absoluteValue

data class Entry<K, V>(val key: K, var value: V)

class MyHashMap<K, V>(private var capacity: Int=16) {
    private var buckets: Array<MutableList<Entry<K, V>>>
    private var _size: Int = 0 // 내부적으로 buckets의 크기를 계산하는 변수

    val size: Int // _size의 값을 조회해 오는 변수(읽기전용)
        get() = _size

    //생성자 초기화
    init {
        @Suppress("UNCHECKED_CAST")
        buckets = Array(capacity) { mutableListOf<Entry<K, V>>() }
    }

    //해시함수
    private fun hash(key: K): Int {
        return (key?.hashCode() ?:0).absoluteValue % capacity
    }

    //초기화
    fun clear(){
        buckets = Array(capacity) { mutableListOf<Entry<K, V>>() }
        _size = 0
    }

    //해당 키가 존재하는지 확인
    fun containsKey(key: K): Boolean{
        val index = hash(key)
        val bucket = buckets[index]
        for (item in bucket){
            if (item.key == key) { return true }
        }
        return false
    }

    //해당 키와 매치되는 값을 찾음
    fun get(key: K): V?{
        val index = hash(key)
        val bucket = buckets[index]
        for (item in bucket){
            if (item.key == key){ return item.value }
        }
        println("일치하는 key값이 없습니다.")
        return null
    }

    //비어있는 맵인지 확인
    fun isEmpty(): Boolean{
        return _size == 0
    }

    //키 목록
    fun keys(): Array<String>{
        val result = mutableListOf<String>()
        buckets.forEachIndexed { index, bucket ->
            bucket.forEachIndexed { item, entry ->
                result.add((entry.key).toString())
            }
        }
        return result.toTypedArray()
    }

    //키-값 삽입
    fun put(key: K, value: V){
        val index = hash(key)
        val bucket = buckets[index]

        for (item in bucket){
            if (item.key == key){
                item.value = value
                println("<${key} : ${value}> 업데이트 완료")
                return
            }
        }
        bucket.add(Entry(key, value))
        _size++
        println("<${key} : ${value}> 추가 완료")
    }

    //해당 키에 있는 값 삭제
    fun remove(key: K){
        val index = hash(key)
        val bucket = buckets[index]
        for (item in bucket){
            if (item.key == key) {
                bucket.remove(item)
                _size--
                println("<${key} : ${item.value}> 삭제 완료")
                return
            }
        }
        println("해당 key값이 없습니다.")
    }

    //전체 아이템 개수
    fun size(): Int{
        return size
    }

    // 디버깅 및 출력 편의를 위한 toString 오버라이드
    override fun toString(): String {
        val sb = StringBuilder("{")
        var first = true
        for (bucket in buckets) {
            for (entry in bucket) {
                if (!first) {
                    sb.append(", ")
                }
                sb.append("${entry.key}=${entry.value}")
                first = false
            }
        }
        sb.append("}")
        return sb.toString()
    }
}

fun main() {
    val myMap = MyHashMap<String, Int>(4) // 충돌 확인하기 위해 적게 잡음
    println(myMap.isEmpty())
    myMap.put("apple", 10)
    myMap.put("banana", 20)
    myMap.put("cherry", 30)
    myMap.put("date", 40)
    println("크기: ${myMap.size}, key: ${myMap.keys().contentToString()}")
    println(""+myMap.isEmpty()+"\n")

    myMap.put("elderberry", 50) // 이쯤에서 충돌 발생 가능성 높음
    myMap.put("fig", 60)
    myMap.containsKey("fig")

    myMap.remove("apple")
    myMap.remove("banana")
    myMap.get("apple")

    myMap.clear()
    println(myMap.keys().contentToString())


}


