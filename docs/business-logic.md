# Business Logic

Carts are persistent and recalculated from database product prices. Checkout creates order snapshots, reduces stock, records inventory changes and clears the cart transactionally. Cancellation restores stock and marks payment refunded when applicable. Payment processing is simulated and never stores real credentials.
