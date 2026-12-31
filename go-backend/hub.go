package main

import (
	"encoding/json"
	"fmt"
	"log"
	"math/rand"
	"sync"

	"github.com/gorilla/websocket"
)

const roomChars = "ABCDEFGHJKLMNPQRSTUVWXYZ"

type Client struct {
	conn       *websocket.Conn
	playerName string
	roomCode   string
	send       chan []byte
}

type Room struct {
	code    string
	members map[string]*Client
}

type Hub struct {
	rooms   map[string]*Room
	clients map[*websocket.Conn]*Client
	mu      sync.Mutex
}

var hub = &Hub{
	rooms:   make(map[string]*Room),
	clients: make(map[*websocket.Conn]*Client),
}

func (h *Hub) addClient(conn *websocket.Conn) *Client {
	client := &Client{
		conn: conn,
		send: make(chan []byte, 256),
	}
	h.mu.Lock()
	h.clients[conn] = client
	h.mu.Unlock()
	return client
}

// called while holding h.mu
func (h *Hub) generateRoomCode() string {
	for {
		b := make([]byte, 4)
		for i := range b {
			b[i] = roomChars[rand.Intn(len(roomChars))]
		}
		code := string(b)
		if _, exists := h.rooms[code]; !exists {
			return code
		}
	}
}

func (h *Hub) createRoom(client *Client) (string, error) {
	if client.playerName == "" {
		return "", fmt.Errorf("must register before creating a room")
	}
	h.mu.Lock()
	defer h.mu.Unlock()
	code := h.generateRoomCode()
	h.rooms[code] = &Room{
		code:    code,
		members: map[string]*Client{client.playerName: client},
	}
	client.roomCode = code
	return code, nil
}

func (h *Hub) joinRoom(client *Client, code string) error {
	if client.playerName == "" {
		return fmt.Errorf("must register before joining a room")
	}
	h.mu.Lock()
	defer h.mu.Unlock()
	room, ok := h.rooms[code]
	if !ok {
		return fmt.Errorf("room not found: %s", code)
	}
	// notify existing members before adding the newcomer
	joined, _ := json.Marshal(map[string]string{
		"type":       "player_joined",
		"playerName": client.playerName,
	})
	for _, member := range room.members {
		select {
		case member.send <- joined:
		default:
		}
	}
	room.members[client.playerName] = client
	client.roomCode = code
	return nil
}

func (h *Hub) removeClient(client *Client) {
	h.mu.Lock()
	defer h.mu.Unlock()
	if client.roomCode != "" {
		if room, ok := h.rooms[client.roomCode]; ok {
			delete(room.members, client.playerName)
			if len(room.members) == 0 {
				delete(h.rooms, client.roomCode)
			} else if client.playerName != "" {
				// notify remaining members
				left, _ := json.Marshal(map[string]string{
					"type":       "player_left",
					"playerName": client.playerName,
				})
				for _, member := range room.members {
					select {
					case member.send <- left:
					default:
					}
				}
			}
		}
	}
	delete(h.clients, client.conn)
	close(client.send)
}

func (h *Hub) broadcast(roomCode string, msg []byte) {
	h.mu.Lock()
	defer h.mu.Unlock()
	room, ok := h.rooms[roomCode]
	if !ok {
		return
	}
	for _, member := range room.members {
		select {
		case member.send <- msg:
		default:
		}
	}
}

func (h *Hub) broadcastExcept(roomCode string, skip *Client, msg []byte) {
	h.mu.Lock()
	defer h.mu.Unlock()
	room, ok := h.rooms[roomCode]
	if !ok {
		return
	}
	for _, member := range room.members {
		if member == skip {
			continue
		}
		select {
		case member.send <- msg:
		default:
		}
	}
}

func (h *Hub) broadcastToRoom(roomCode string, payload any) {
	data, _ := json.Marshal(payload)
	h.broadcast(roomCode, data)
}

func (h *Hub) handleMessage(client *Client, raw []byte) {
	var msg map[string]string
	if err := json.Unmarshal(raw, &msg); err != nil {
		log.Printf("Invalid JSON from %s: %v", client.conn.RemoteAddr(), err)
		return
	}

	switch msg["type"] {
	case "register":
		h.mu.Lock()
		client.playerName = msg["playerName"]
		h.mu.Unlock()
		log.Printf("Registered player: %s", msg["playerName"])

	case "create_room":
		code, err := h.createRoom(client)
		if err != nil {
			sendError(client, err.Error())
			return
		}
		reply, _ := json.Marshal(map[string]string{"type": "room_created", "roomCode": code})
		client.send <- reply
		log.Printf("%s created room %s", client.playerName, code)

	case "join_room":
		if err := h.joinRoom(client, msg["roomCode"]); err != nil {
			sendError(client, err.Error())
			return
		}
		reply, _ := json.Marshal(map[string]string{"type": "room_joined", "roomCode": msg["roomCode"]})
		client.send <- reply
		log.Printf("%s joined room %s", client.playerName, msg["roomCode"])

	case "advancement":
		if client.roomCode == "" {
			log.Printf("Advancement from %s but not in a room, dropping", client.playerName)
			return
		}
		advId := msg["advancementId"]
		displayName := resolveAdvancementName(advId)
		reply, _ := json.Marshal(map[string]string{
			"type":          "advancement",
			"playerName":    client.playerName,
			"advancementId": advId,
			"displayName":   displayName,
		})
		h.broadcastExcept(client.roomCode, client, reply)
		log.Printf("%s earned %s", client.playerName, displayName)

	case "start_race":
		if client.roomCode == "" {
			sendError(client, "must be in a room to start a race")
			return
		}
		seed := rand.Int63()
		h.broadcastToRoom(client.roomCode, map[string]any{
			"type": "race_started",
			"seed": seed,
		})
		log.Printf("%s started race in room %s with seed %d", client.playerName, client.roomCode, seed)

	default:
		log.Printf("Unknown message type '%s' from %s", msg["type"], client.conn.RemoteAddr())
	}
}

func sendError(client *Client, message string) {
	reply, _ := json.Marshal(map[string]string{"type": "error", "message": message})
	client.send <- reply
}
