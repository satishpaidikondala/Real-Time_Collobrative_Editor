#!/usr/bin/env bash

# test-websocket.sh

echo "Creating document..."
RESPONSE=$(curl -s -X POST -H "Content-Type: application/json" \
  -d '{"title": "OT Test", "content": "abc"}' \
  http://localhost:8080/api/documents)

echo "Document response: $RESPONSE"

if [[ $RESPONSE =~ \"id\":\"([^\"]+)\" ]]; then
    DOC_ID="${BASH_REMATCH[1]}"
else
    echo "Failed to get document ID"
    exit 1
fi

echo "Created Document with ID: $DOC_ID"

sleep 1

echo "Starting concurrent OT test via WebSockets..."

# Client A sends an insert at position 0
echo "{\"type\":\"JOIN\",\"documentId\":\"$DOC_ID\",\"userId\":\"userA\",\"username\":\"Alice\"}" > clientA_input.txt
# Give server a tiny moment to process JOIN, then send OPERATION
echo "{\"type\":\"OPERATION\",\"documentId\":\"$DOC_ID\",\"userId\":\"userA\",\"operation\":{\"type\":\"insert\",\"position\":0,\"text\":\"X\"},\"clientVersion\":0}" >> clientA_input.txt

# Client B sends an insert at position 3
echo "{\"type\":\"JOIN\",\"documentId\":\"$DOC_ID\",\"userId\":\"userB\",\"username\":\"Bob\"}" > clientB_input.txt
echo "{\"type\":\"OPERATION\",\"documentId\":\"$DOC_ID\",\"userId\":\"userB\",\"operation\":{\"type\":\"insert\",\"position\":3,\"text\":\"Y\"},\"clientVersion\":0}" >> clientB_input.txt

# Start both clients in background. We use sleep to space out the messages slightly so JOIN processes before OPERATION
# wscat handles standard input line by line.
wscat -c ws://localhost:8080/ws < clientA_input.txt > clientA_output.txt 2>&1 &
PID_A=$!

wscat -c ws://localhost:8080/ws < clientB_input.txt > clientB_output.txt 2>&1 &
PID_B=$!

wait $PID_A
wait $PID_B

sleep 2

echo "Client A Output:"
cat clientA_output.txt

echo "Client B Output:"
cat clientB_output.txt

echo "Fetching final document state..."
curl -s http://localhost:8080/api/documents/$DOC_ID
echo ""