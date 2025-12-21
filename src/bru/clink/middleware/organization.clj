(ns bru.clink.middleware.organization
  "Middleware to extract and validate organization context for multi-tenancy")

(defn wrap-organization-context
  "Extract organization ID from request headers and validate.
     Expects X-Organization-ID header to be present in the request.
     Returns 400 Bad Request if header is missing.
     Adds :organization-id to request map for downstream handlers."
  [handler]
  (fn [request]
    (let [org-id (get-in request [:headers "x-organization-id"])]
      (if org-id
        (handler (assoc request :organization-id org-id))
        {:status 400
         :body {:error "Missing X-Organization-ID header"
                :message "Organization ID must be provided in X-Organization-ID header"}}))))