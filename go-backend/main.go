package main

import (
	"fmt"
	"log"
	"net/http"

	"github.com/gorilla/websocket"
)

var upgrader = websocket.Upgrader{
	ReadBufferSize:  1024,
	WriteBufferSize: 1024,
	// FIXME: restrict origins in prod
	CheckOrigin: func(r *http.Request) bool {
		return true
	},
}

func (c *Client) writePump() {
	defer c.conn.Close()
	for msg := range c.send {
		if err := c.conn.WriteMessage(websocket.TextMessage, msg); err != nil {
			log.Printf("Write error for %s: %v", c.playerName, err)
			return
		}
	}
}

func (c *Client) readPump(h *Hub) {
	for {
		_, message, err := c.conn.ReadMessage()
		if err != nil {
			if websocket.IsUnexpectedCloseError(err, websocket.CloseGoingAway, websocket.CloseAbnormalClosure) {
				log.Printf("Read error for %s: %v", c.playerName, err)
			}
			break
		}
		h.handleMessage(c, message)
	}
}

func handleWebSocket(w http.ResponseWriter, r *http.Request) {
	conn, err := upgrader.Upgrade(w, r, nil)
	if err != nil {
		log.Printf("Failed to upgrade connection: %v", err)
		return
	}
	log.Printf("Client connected from %s", conn.RemoteAddr())
	client := hub.addClient(conn)
	go client.writePump()
	client.readPump(hub)
	hub.removeClient(client)
	log.Printf("Client disconnected: %s", client.playerName)
}

func main() {
	http.HandleFunc("/ws", handleWebSocket)
	port := ":8080"
	fmt.Printf("WebSocket server listening on port %s\n", port)
	if err := http.ListenAndServe(port, nil); err != nil {
		log.Fatal("Server failed to start:", err)
	}
}
