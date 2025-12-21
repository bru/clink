;; ---------------------------------------------------------
;; bru.clink.service-test
;;
;; Example unit tests for bru.clink
;;
;; - `deftest` - test a specific function
;; - `testing` logically group assertions within a function test
;; - `is` assertion:  expected value then function call
;; ---------------------------------------------------------

(ns bru.clink.service-test
  (:require [clojure.test :refer [deftest is testing]]
            [bru.clink.service :as clink]))

(deftest service-test
  (testing "TODO: Start with a failing test, make it pass, then refactor"

    ;; TODO: fix greet function to pass test
    (is (= "bru clink service developed by the secret engineering team"
           (clink/greet)))

    ;; TODO: fix test by calling greet with {:team-name "Practicalli Engineering"}
    (is (= (clink/greet "Practicalli Engineering")
           "bru clink service developed by the Practicalli Engineering team"))))
