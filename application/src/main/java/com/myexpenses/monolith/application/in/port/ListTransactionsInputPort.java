package com.myexpenses.monolith.application.in.port;

import com.myexpenses.monolith.application.in.model.ListTransactionsQuery;
import com.myexpenses.monolith.application.in.model.TransactionPage;

public interface ListTransactionsInputPort {

    TransactionPage list(ListTransactionsQuery query);
}
