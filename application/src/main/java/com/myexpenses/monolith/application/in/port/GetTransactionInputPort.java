package com.myexpenses.monolith.application.in.port;

import com.myexpenses.monolith.application.in.model.TransactionView;
import com.myexpenses.monolith.domain.transaction.TransactionId;

public interface GetTransactionInputPort {

    TransactionView get(TransactionId id);
}
