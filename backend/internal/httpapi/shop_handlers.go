package httpapi

import (
	"net/http"

	"github.com/sabbir073/deshbujhi/backend/internal/game"
)

func (s *Server) GetShop(w http.ResponseWriter, r *http.Request) {
	shop, err := s.game.Shop(r.Context(), identityFrom(r.Context()).UserID)
	if err != nil {
		s.playError(w, r, "load shop", err)
		return
	}
	writeJSON(w, http.StatusOK, toShop(shop))
}

func (s *Server) BuyShopItem(w http.ResponseWriter, r *http.Request, itemKey ShopItemKey) {
	shop, err := s.game.Buy(r.Context(), identityFrom(r.Context()).UserID, itemKey)
	if err != nil {
		s.playError(w, r, "buy shop item", err)
		return
	}
	writeJSON(w, http.StatusOK, toShop(shop))
}

func (s *Server) WearFrame(w http.ResponseWriter, r *http.Request) {
	var req WearFrameRequest
	if !decodeJSON(w, r, &req) {
		return
	}
	shop, err := s.game.WearFrame(r.Context(), identityFrom(r.Context()).UserID, req.ItemKey)
	if err != nil {
		s.playError(w, r, "wear frame", err)
		return
	}
	writeJSON(w, http.StatusOK, toShop(shop))
}

func toShop(shop game.Shop) Shop {
	items := make([]ShopItem, 0, len(shop.Items))
	for _, item := range shop.Items {
		items = append(items, ShopItem{
			Key:       item.Key,
			Kind:      ShopItemKind(item.Kind),
			Price:     item.Price,
			Quantity:  item.Quantity,
			Color:     item.Color,
			BestValue: item.BestValue,
			Owned:     item.Owned,
			Equipped:  item.Equipped,
		})
	}
	return Shop{Coins: shop.Coins, Shields: shop.Shields, ShieldLimit: game.MaxShields, Items: items}
}
