package main

import (
	"bytes"
	"image"
	_ "image/jpeg"
	_ "image/png"
	"io"
	"net/http"
	"regexp"

	"gorm.io/gorm"
	"gorm.io/gorm/clause"
	"split-wise/internal/group"
	"split-wise/internal/httputil"
)

type expensePhoto struct {
	ID          string `gorm:"primaryKey"`
	GroupID     uint
	CreatedBy   uint
	ContentType string
	Data        []byte
}

var photoID = regexp.MustCompile(`^[a-f0-9-]{36}$`)

func (api *API) uploadExpensePhoto(res http.ResponseWriter, req *http.Request) {
	id := req.PathValue("photoID")
	if !photoID.MatchString(id) {
		httputil.WriteError(res, 400, "Invalid photo ID")
		return
	}
	data, err := io.ReadAll(http.MaxBytesReader(res, req.Body, 5<<20))
	if err != nil {
		httputil.WriteError(res, 413, "Choose a photo smaller than 5 MB")
		return
	}
	config, format, err := image.DecodeConfig(bytes.NewReader(data))
	if err != nil || (format != "jpeg" && format != "png") ||
		config.Width <= 0 || config.Height <= 0 || int64(config.Width)*int64(config.Height) > 40_000_000 {
		httputil.WriteError(res, 400, "Choose a JPEG or PNG photo up to 40 megapixels")
		return
	}
	api.groupAction(res, req, 200, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		record := expensePhoto{id, g.ID, currentUser(req), "image/" + format, data}
		if err := tx.Clauses(clause.OnConflict{DoNothing: true}).Create(&record).Error; err != nil {
			return nil, err
		}
		var existing expensePhoto
		if err := tx.First(&existing, "id = ?", id).Error; err != nil {
			return nil, err
		}
		if existing.GroupID != g.ID || existing.CreatedBy != currentUser(req) ||
			!bytes.Equal(existing.Data, data) {
			return nil, problem(409, "Photo ID already used")
		}
		return map[string]string{"id": id}, nil
	})
}

func (api *API) getExpensePhoto(res http.ResponseWriter, req *http.Request) {
	value, err := api.withGroup(req, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		var photo expensePhoto
		err := tx.First(&photo, "id = ? AND group_id = ?", req.PathValue("photoID"), g.ID).Error
		return photo, err
	})
	if err != nil {
		writeAPIError(res, err)
		return
	}
	photo := value.(expensePhoto)
	res.Header().Set("Content-Type", photo.ContentType)
	res.Header().Set("X-Content-Type-Options", "nosniff")
	res.Header().Set("Cache-Control", "no-store")
	res.Write(photo.Data)
}
