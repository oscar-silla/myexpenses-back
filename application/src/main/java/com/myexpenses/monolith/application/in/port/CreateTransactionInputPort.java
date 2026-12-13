package com.myexpenses.monolith.application.in.port;

import com.myexpenses.monolith.application.in.model.CreateTransactionCommand;
import com.myexpenses.monolith.application.in.model.TransactionView;

public interface CreateTransactionInputPort {

    TransactionView create(CreateTransactionCommand command);
}
