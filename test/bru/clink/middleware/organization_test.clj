(ns bru.clink.middleware.organization-test
  "Unit tests for organization context middleware"
  (:require
   [clojure.test :refer [deftest is testing]]
   [bru.clink.middleware.organization :as org-middleware]))

(deftest wrap-organization-context-test
  (testing "Extracts organization ID from request header and adds to request"
    (let [test-handler (fn [request]
                         {:status 200
                          :body {:org-id (:organization-id request)}})
          wrapped-handler (org-middleware/wrap-organization-context test-handler)
          request {:headers {"x-organization-id" "org-123"}
                   :uri "/api/v1/timeslips"}
          response (wrapped-handler request)]
      (is (= 200 (:status response)))
      (is (= "org-123" (get-in response [:body :org-id])))))

  (testing "Returns 400 when X-Organization-ID header is missing"
    (let [test-handler (fn [_request]
                         {:status 200
                          :body {:message "Should not reach here"}})
          wrapped-handler (org-middleware/wrap-organization-context test-handler)
          request {:headers {}
                   :uri "/api/v1/timeslips"}
          response (wrapped-handler request)]
      (is (= 400 (:status response)))
      (is (= "Missing X-Organization-ID header" (get-in response [:body :error])))
      (is (some? (get-in response [:body :message])))))

  (testing "Returns 400 when headers map exists but X-Organization-ID is nil"
    (let [test-handler (fn [_request]
                         {:status 200
                          :body {:message "Should not reach here"}})
          wrapped-handler (org-middleware/wrap-organization-context test-handler)
          request {:headers {"content-type" "application/json"}
                   :uri "/api/v1/timeslips"}
          response (wrapped-handler request)]
      (is (= 400 (:status response)))
      (is (= "Missing X-Organization-ID header" (get-in response [:body :error])))))

  (testing "Header name is case-sensitive (lowercase)"
    (let [test-handler (fn [request]
                         {:status 200
                          :body {:org-id (:organization-id request)}})
          wrapped-handler (org-middleware/wrap-organization-context test-handler)
          request {:headers {"x-organization-id" "org-456"}
                   :uri "/api/v1/timeslips"}
          response (wrapped-handler request)]
      (is (= 200 (:status response)))
      (is (= "org-456" (get-in response [:body :org-id])))))

  (testing "Uppercase header should NOT work (Ring normalizes to lowercase)"
    (let [test-handler (fn [_request]
                         {:status 200
                          :body {:message "Should not reach here"}})
          wrapped-handler (org-middleware/wrap-organization-context test-handler)
          ;; Ring middleware normalizes headers to lowercase
          ;; This test assumes headers are already normalized
          request {:headers {"X-Organization-ID" "org-789"}
                   :uri "/api/v1/timeslips"}
          response (wrapped-handler request)]
      ;; Since Ring normalizes headers to lowercase, uppercase won't match
      (is (= 400 (:status response)))))

  (testing "Organization ID can contain various characters"
    (let [test-handler (fn [request]
                         {:status 200
                          :body {:org-id (:organization-id request)}})
          wrapped-handler (org-middleware/wrap-organization-context test-handler)]
      ;; Test with UUID format
      (let [request {:headers {"x-organization-id" "550e8400-e29b-41d4-a716-446655440000"}
                     :uri "/api/v1/timeslips"}
            response (wrapped-handler request)]
        (is (= 200 (:status response)))
        (is (= "550e8400-e29b-41d4-a716-446655440000" (get-in response [:body :org-id]))))

      ;; Test with alphanumeric with dashes
      (let [request {:headers {"x-organization-id" "org-test-123"}
                     :uri "/api/v1/timeslips"}
            response (wrapped-handler request)]
        (is (= 200 (:status response)))
        (is (= "org-test-123" (get-in response [:body :org-id]))))

      ;; Test with simple string
      (let [request {:headers {"x-organization-id" "acme"}
                     :uri "/api/v1/timeslips"}
            response (wrapped-handler request)]
        (is (= 200 (:status response)))
        (is (= "acme" (get-in response [:body :org-id]))))))

  (testing "Empty string organization ID is treated as missing"
    (let [test-handler (fn [_request]
                         {:status 200
                          :body {:message "Should not reach here"}})
          wrapped-handler (org-middleware/wrap-organization-context test-handler)
          request {:headers {"x-organization-id" ""}
                   :uri "/api/v1/timeslips"}
          response (wrapped-handler request)]
      ;; Empty string is falsy in Clojure, should fail validation
      (is (= 400 (:status response)))))

  (testing "Middleware preserves other request data"
    (let [test-handler (fn [request]
                         {:status 200
                          :body {:org-id (:organization-id request)
                                 :uri (:uri request)
                                 :method (:request-method request)
                                 :params (:params request)}})
          wrapped-handler (org-middleware/wrap-organization-context test-handler)
          request {:headers {"x-organization-id" "org-preserve-test"}
                   :uri "/api/v1/timeslips"
                   :request-method :get
                   :params {:from-date "2024-01-01"}}
          response (wrapped-handler request)]
      (is (= 200 (:status response)))
      (is (= "org-preserve-test" (get-in response [:body :org-id])))
      (is (= "/api/v1/timeslips" (get-in response [:body :uri])))
      (is (= :get (get-in response [:body :method])))
      (is (= {:from-date "2024-01-01"} (get-in response [:body :params]))))))
