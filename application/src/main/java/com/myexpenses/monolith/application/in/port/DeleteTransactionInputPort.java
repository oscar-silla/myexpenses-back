package com.myexpenses.monolith.application.in.port;

import com.myexpenses.monolith.domain.transaction.TransactionId;

public interface DeleteTransactionInputPort {

    void delete(TransactionId id);
}
