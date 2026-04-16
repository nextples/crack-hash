const replicaSetConfig = {
  _id: "rs0",
  members: [
    { _id: 0, host: "mongodb-primary:27017", priority: 3 },
    { _id: 1, host: "mongodb-secondary-1:27017", priority: 1 },
    { _id: 2, host: "mongodb-secondary-2:27017", priority: 1 },
  ],
};

function isInitialized() {
  try {
    rs.status();
    return true;
  } catch (error) {
    if (error.codeName === "NotYetInitialized") {
      return false;
    }
    throw error;
  }
}

if (!isInitialized()) {
  rs.initiate(replicaSetConfig);
}
