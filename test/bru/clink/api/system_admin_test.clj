(ns bru.clink.api.system-admin-test
  "Unit tests for system admin API handlers"
  (:require
   [clojure.test :refer [deftest is testing]]
   [bru.clink.api.system-admin :as system-admin]))

(deftest status-handler-test
  (testing "Status handler returns alive response"
    (let [response (system-admin/status {})]
      (is (map? response))
      (is (= 200 (:status response)))
      (is (= "bru clink Service" (get-in response [:body :application])))
      (is (= "Alive" (get-in response [:body :status])))))

  (testing "Status handler is constant (always returns same response)"
    (let [response1 (system-admin/status {})
          response2 (system-admin/status {:some "data"})
          response3 (system-admin/status nil)]
      (is (= response1 response2 response3))))

  (testing "Status handler ignores request data"
    (let [complex-request {:headers {"x-organization-id" "org-123"}
                           :uri "/system-admin/status"
                           :request-method :get
                           :body-params {:some "data"}}
          response (system-admin/status complex-request)]
      (is (= 200 (:status response)))
      (is (= "bru clink Service" (get-in response [:body :application])))
      (is (= "Alive" (get-in response [:body :status]))))))

(deftest routes-test
  (testing "Routes function returns correct structure"
    (let [routes (system-admin/routes)]
      (is (vector? routes))
      (is (= "/system-admin" (first routes)))
      (is (map? (second routes)))
      (is (= ["Application Support"] (get-in routes [1 :swagger :tags])))))

  (testing "Routes include /status endpoint"
    (let [[_path _config & endpoints] (system-admin/routes)]
      (is (some #(= "/status" (first %)) endpoints))))

  (testing "Status endpoint configuration"
    (let [[_path _config & endpoints] (system-admin/routes)
          status-endpoint (first (filter #(= "/status" (first %)) endpoints))
          [_endpoint-path endpoint-config] status-endpoint]
      (is (map? endpoint-config))
      (is (contains? endpoint-config :get))
      (is (= "Status of bru clink service" (get-in endpoint-config [:get :summary])))
      (is (some? (get-in endpoint-config [:get :description])))
      (is (map? (get-in endpoint-config [:get :responses])))
      (is (= system-admin/status (get-in endpoint-config [:get :handler]))))))

(deftest response-structure-test
  (testing "Status response has required fields"
    (let [response (system-admin/status {})]
      (is (contains? response :status))
      (is (contains? response :body))
      (is (contains? (:body response) :application))
      (is (contains? (:body response) :status))))

  (testing "Status response body values are strings"
    (let [response (system-admin/status {})
          body (:body response)]
      (is (string? (:application body)))
      (is (string? (:status body)))))

  (testing "Status code is 200 OK"
    (let [response (system-admin/status {})]
      (is (= 200 (:status response))))))
