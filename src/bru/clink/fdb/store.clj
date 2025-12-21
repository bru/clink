(ns bru.clink.fdb.store
  "FoundationDB Record Store management with multi-tenant isolation"
  (:import
   [com.apple.foundationdb.record.provider.foundationdb FDBRecordStore FDBDatabase]
   [com.apple.foundationdb.directory DirectoryLayer]
   [java.util.function Function]
   [java.util.concurrent CompletableFuture]))

(defn with-record-store
  "Execute function f with a record store for the given organization.
   Automatically handles transaction context, commits, and retries using database.run().

   Parameters:
   - fdb-database: FDBDatabase instance (Record Layer wrapper)
   - metadata: RecordMetaData instance
   - organization-id: String identifying the tenant organization
   - f: Function that takes a FDBRecordStore and returns a result

   Returns: Result of function f

   Example:
   (with-record-store fdb-database metadata \"org-123\"
     (fn [store]
       (create-timeslip store {...})))"
  [^FDBDatabase fdb-database metadata organization-id f]
  (.run fdb-database
        (reify Function
          (apply [_ context]
            (let [dir-layer (DirectoryLayer/getDefault)
                  ;; Create or open directory for this organization
                  ;; Get underlying transaction from Record Layer context
                  path-future (.createOrOpen dir-layer
                                             (.ensureActive context)
                                             ["timeslips" organization-id])
                  path (.join ^CompletableFuture path-future)
                  ;; Build record store for this organization
                  ;; createOrOpen() is synchronous within transaction context
                  store (-> (FDBRecordStore/newBuilder)
                            (.setMetaDataProvider metadata)
                            (.setSubspace path)
                            (.setContext context)
                            (.createOrOpen))]
              (f store))))))
