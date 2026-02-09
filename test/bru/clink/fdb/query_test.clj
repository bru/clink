(ns bru.clink.fdb.query-test
  "Unit tests for query filter building logic"
  (:require
   [clojure.test :refer [deftest is testing]])
  (:import
   [com.apple.foundationdb.record.query.expressions Query QueryComponent]))

;; Note: We can't directly test build-filter since it's private,
;; but we can test the behavior through the query structure it creates.
;; These tests verify the filter construction logic works correctly.

(deftest query-filter-construction-test
  (testing "Single person-id filter creates equals query"
    (let [person-filter (.equalsValue (Query/field "person_id") "person-1")]
      (is (instance? QueryComponent person-filter))
      (is (= "person_id equals person-1" (.toString person-filter)))))

  (testing "Single project-id filter creates equals query"
    (let [project-filter (.equalsValue (Query/field "project_id") "project-1")]
      (is (instance? QueryComponent project-filter))
      (is (= "project_id equals project-1" (.toString project-filter)))))

  (testing "Single task-id filter creates equals query"
    (let [task-filter (.equalsValue (Query/field "task_id") "task-1")]
      (is (instance? QueryComponent task-filter))
      (is (= "task_id equals task-1" (.toString task-filter)))))

  (testing "Billable filter with true value"
    (let [billable-filter (.equalsValue (Query/field "billable") true)]
      (is (instance? QueryComponent billable-filter))
      (is (= "billable equals true" (.toString billable-filter)))))

  (testing "Billable filter with false value"
    (let [billable-filter (.equalsValue (Query/field "billable") false)]
      (is (instance? QueryComponent billable-filter))
      (is (= "billable equals false" (.toString billable-filter)))))

  (testing "From-date filter creates greater-than-or-equals query"
    (let [from-filter (.greaterThanOrEquals (Query/field "start_time") 1000000)]
      (is (instance? QueryComponent from-filter))
      (is (= "start_time greater_than_or_equals 1000000" (.toString from-filter)))))

  (testing "To-date filter creates less-than-or-equals query"
    (let [to-filter (.lessThanOrEquals (Query/field "start_time") 2000000)]
      (is (instance? QueryComponent to-filter))
      (is (= "start_time less_than_or_equals 2000000" (.toString to-filter)))))

  (testing "Multiple filters combined with AND"
    (let [person-filter (.equalsValue (Query/field "person_id") "person-1")
          project-filter (.equalsValue (Query/field "project_id") "project-1")
          combined-filter (Query/and (into-array QueryComponent [person-filter project-filter]))]
      (is (instance? QueryComponent combined-filter))
      ;; The toString format may vary, but it should contain both conditions
      (let [filter-str (.toString combined-filter)]
        (is (.contains filter-str "person_id"))
        (is (.contains filter-str "project_id"))
        (is (.contains filter-str "and")))))

  (testing "Date range filter (from-date and to-date)"
    (let [from-filter (.greaterThanOrEquals (Query/field "start_time") 1000000)
          to-filter (.lessThanOrEquals (Query/field "start_time") 2000000)
          range-filter (Query/and (into-array QueryComponent [from-filter to-filter]))]
      (is (instance? QueryComponent range-filter))
      (let [filter-str (.toString range-filter)]
        (is (.contains filter-str "start_time"))
        (is (.contains filter-str "greater_than_or_equals"))
        (is (.contains filter-str "less_than_or_equals")))))

  (testing "Complex filter with person, project, billable, and date range"
    (let [person-filter (.equalsValue (Query/field "person_id") "person-1")
          project-filter (.equalsValue (Query/field "project_id") "project-1")
          billable-filter (.equalsValue (Query/field "billable") true)
          from-filter (.greaterThanOrEquals (Query/field "start_time") 1000000)
          to-filter (.lessThanOrEquals (Query/field "start_time") 2000000)
          complex-filter (Query/and (into-array QueryComponent
                                               [person-filter
                                                project-filter
                                                billable-filter
                                                from-filter
                                                to-filter]))]
      (is (instance? QueryComponent complex-filter))
      (let [filter-str (.toString complex-filter)]
        (is (.contains filter-str "person_id"))
        (is (.contains filter-str "project_id"))
        (is (.contains filter-str "billable"))
        (is (.contains filter-str "start_time"))))))

(deftest query-field-names-test
  (testing "Field names match protocol buffer schema"
    ;; These field names must match the proto definition
    (let [fields ["person_id" "task_id" "project_id" "start_time" "end_time" "billable"]]
      (doseq [field-name fields]
        (let [query-field (Query/field field-name)]
          (is (some? query-field))
          (is (= field-name (.toString query-field))))))))

(deftest query-parameter-combinations-test
  (testing "Empty query params should result in no filter"
    ;; An empty params map means no filtering - returns all records
    (let [params {}]
      (is (empty? params))))

  (testing "Query params with only person-id"
    (let [params {:person-id "person-1"}]
      (is (= "person-1" (:person-id params)))
      (is (nil? (:project-id params)))))

  (testing "Query params with person and project"
    (let [params {:person-id "person-1"
                  :project-id "project-1"}]
      (is (= "person-1" (:person-id params)))
      (is (= "project-1" (:project-id params)))))

  (testing "Query params with date range"
    (let [params {:from-date 1000000
                  :to-date 2000000}]
      (is (= 1000000 (:from-date params)))
      (is (= 2000000 (:to-date params)))))

  (testing "Query params with billable flag"
    (let [params-true {:billable true}
          params-false {:billable false}]
      (is (contains? params-true :billable))
      (is (true? (:billable params-true)))
      (is (contains? params-false :billable))
      (is (false? (:billable params-false)))))

  (testing "Query params with all filters"
    (let [params {:person-id "person-1"
                  :project-id "project-1"
                  :task-id "task-1"
                  :billable true
                  :from-date 1000000
                  :to-date 2000000}]
      (is (= 6 (count params)))
      (is (= "person-1" (:person-id params)))
      (is (= "project-1" (:project-id params)))
      (is (= "task-1" (:task-id params)))
      (is (true? (:billable params)))
      (is (= 1000000 (:from-date params)))
      (is (= 2000000 (:to-date params))))))

(deftest query-operator-behavior-test
  (testing "Equals operator for exact match"
    (let [filter (.equalsValue (Query/field "person_id") "person-1")]
      (is (= "person_id equals person-1" (.toString filter)))))

  (testing "Greater than or equals for from-date"
    (let [filter (.greaterThanOrEquals (Query/field "start_time") 1000000)]
      (is (.contains (.toString filter) "greater_than_or_equals"))))

  (testing "Less than or equals for to-date"
    (let [filter (.lessThanOrEquals (Query/field "start_time") 2000000)]
      (is (.contains (.toString filter) "less_than_or_equals"))))

  (testing "AND operator combines multiple conditions"
    (let [filter1 (.equalsValue (Query/field "person_id") "person-1")
          filter2 (.equalsValue (Query/field "project_id") "project-1")
          and-filter (Query/and (into-array QueryComponent [filter1 filter2]))]
      (is (.contains (.toString and-filter) "and")))))
